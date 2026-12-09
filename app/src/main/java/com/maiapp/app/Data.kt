package com.maiapp.app

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Un'abitudine periodica.
 * days  = maschera dei giorni attivi (bit 0 = lunedi' ... bit 6 = domenica)
 * startMin / endMin = inizio e fine (minuti dalla mezzanotte). Per le abitudini "Mai" startMin e' l'ora del messaggio.
 * rewardEvery = ogni quanti completamenti arriva 1 gettone premio (0 = nessuno); awarded = gettoni gia' dati
 * log   = giorno (epochDay) -> quante volte e' stata fatta quel giorno (per "Mai": quanti cedimenti)
 */
data class Habit(
    val id: Long,
    val name: String,
    val icon: Int,
    val color: Int,
    val minutes: Int,
    val target: Int,
    val days: Int,
    val created: Long,
    val log: Map<Long, Int> = emptyMap(),
    val timer: Boolean = false,
    /** 0 = da completare, 1 = "Mai" (da evitare): in questo caso il log conta i cedimenti. */
    val type: Int = 0,
    val startMin: Int = 9 * 60,
    val endMin: Int = 10 * 60,
    val rewardEvery: Int = 0,
    val awarded: Int = 0
)

val Habit.avoid: Boolean get() = type == 1

/** Il timer e' attivo solo per abitudini semplici (obiettivo 1) con una durata. */
val Habit.useTimer: Boolean get() = timer && target == 1 && minutes > 0

/**
 * Minuto del secondo avviso: X minuti prima della fine, con X = minuti richiesti per completarla.
 * Nessun secondo avviso per le abitudini "Mai", ne' se cadrebbe prima o insieme all'inizio.
 */
fun Habit.lastCallMinutes(): Int? {
    if (type == 1) return null
    val m = endMin - minutes
    return if (m > startMin) m else null
}

/** Giorni in cui l'obiettivo e' stato raggiunto (per i gettoni premio). */
fun Habit.doneDays(): Int = log.count { (_, v) -> v >= target }

/** "Mai": giorni attivi gia' finiti (oggi escluso, puo' ancora cedere) senza cedimenti. */
fun Habit.cleanPastDays(today: Long): Int {
    var n = 0
    var d = created
    while (d < today) {
        if (scheduled(d) && count(d) == 0) n++
        d++
    }
    return n
}

/** Quanto conta per i gettoni: giorni completati (da completare) o giorni senza cedere (Mai). */
fun Habit.rewardCount(today: Long): Int = if (type == 1) cleanPastDays(today) else doneDays()

fun fmtHM(m: Int): String = "%02d:%02d".format(m / 60, m % 60)

/** Giorni attivi senza cedimenti da quando e' stata creata (solo per "Mai"). */
fun Habit.cleanDays(today: Long): Int {
    var n = 0
    var d = created
    while (d <= today) {
        if (scheduled(d) && count(d) == 0) n++
        d++
    }
    return n
}

fun Habit.count(day: Long): Int = log[day] ?: 0
/** Da completare: obiettivo raggiunto. Da evitare: nessun cedimento in quel giorno. */
fun Habit.isDone(day: Long): Boolean = if (type == 1) count(day) == 0 else count(day) >= target

fun Habit.scheduled(day: Long): Boolean {
    val dow = LocalDate.ofEpochDay(day).dayOfWeek.value - 1
    return ((days shr dow) and 1) == 1
}

/** L'abitudine conta in quel giorno (e' un giorno attivo e non precede la creazione). */
fun Habit.applies(day: Long): Boolean = day >= created && scheduled(day)

/** Serie attuale: giorni attivi consecutivi completati (oggi non ancora fatto non interrompe la serie). */
fun Habit.streak(today: Long): Int {
    var d = today
    var n = 0
    var g = 0
    if (type == 1) {
        // "Mai": giorni attivi consecutivi senza cedimenti (oggi compreso, finche' non si cede)
        while (d >= created && g < 3700) {
            if (scheduled(d)) {
                if (isDone(d)) n++ else break
            }
            d--
            g++
        }
        return n
    }
    if (applies(d) && !isDone(d)) d--
    while (g < 3700) {
        if (scheduled(d)) {
            if (isDone(d)) n++ else break
        }
        d--
        g++
    }
    return n
}

fun Habit.bestStreak(today: Long): Int {
    val start = minOf(created, log.keys.minOrNull() ?: created)
    var best = 0
    var run = 0
    var d = start
    while (d <= today) {
        if (scheduled(d)) {
            if (isDone(d)) {
                run++
                if (run > best) best = run
            } else if (d != today) {
                run = 0
            }
        }
        d++
    }
    return best
}

/** (completate, totali) di un giorno. */
fun dayStats(habits: List<Habit>, day: Long): Pair<Int, Int> {
    val a = habits.filter { it.applies(day) }
    return a.count { it.isDone(day) } to a.size
}

fun dayFrac(habits: List<Habit>, day: Long): Float {
    val (d, t) = dayStats(habits, day)
    return if (t == 0) 0f else d.toFloat() / t
}

private fun Habit.toJson(): JSONObject {
    val lo = JSONObject()
    for ((k, v) in log) lo.put(k.toString(), v)
    return JSONObject()
        .put("id", id).put("name", name).put("icon", icon).put("color", color)
        .put("minutes", minutes).put("target", target)
        .put("days", days).put("created", created).put("log", lo).put("timer", timer).put("type", type)
        .put("start", startMin).put("end", endMin).put("reward", rewardEvery).put("awarded", awarded)
}

private fun habitFrom(o: JSONObject): Habit {
    val m = HashMap<Long, Int>()
    val lo = o.optJSONObject("log")
    if (lo != null) {
        val keys = lo.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            m[k.toLong()] = lo.getInt(k)
        }
    }
    // Migrazione dalle vecchie fasce orarie (mattina, pomeriggio...) a inizio/fine
    val type = o.optInt("type", 0)
    val oldSlot = o.optInt("slot", 0)
    val oldNotify = o.optInt("notifyAt", -1)
    val defStart = when {
        oldNotify >= 0 -> oldNotify
        type == 1 -> 20 * 60
        else -> when (oldSlot) {
            0 -> 8 * 60
            1 -> 14 * 60
            2 -> 19 * 60
            3 -> 22 * 60
            else -> 9 * 60
        }
    }
    val start = o.optInt("start", defStart).coerceIn(0, 1438)
    val end = o.optInt("end", minOf(start + 60, 1439)).coerceIn(start + 1, 1439)
    return Habit(
        id = o.getLong("id"),
        name = o.getString("name"),
        icon = o.optInt("icon", 0),
        color = o.optInt("color", 0),
        minutes = o.optInt("minutes", 0),
        target = o.optInt("target", 1).coerceAtLeast(1),
        days = o.optInt("days", 127),
        created = o.optLong("created", LocalDate.now().toEpochDay()),
        log = m,
        timer = o.optBoolean("timer", false),
        type = type,
        startMin = start,
        endMin = end,
        rewardEvery = o.optInt("reward", 0),
        awarded = o.optInt("awarded", 0)
    )
}

/** Legge le abitudini salvate (usata anche dal ricevitore dei promemoria). */
fun loadHabits(sp: SharedPreferences): List<Habit> {
    val out = ArrayList<Habit>()
    try {
        val arr = JSONArray(sp.getString("habits", "[]") ?: "[]")
        for (i in 0 until arr.length()) out.add(habitFrom(arr.getJSONObject(i)))
    } catch (e: Exception) {
        out.clear()
    }
    return out
}

/** Premio del negozio, inserito a mano: nome e valore in gettoni. */
data class Reward(val id: Long, val name: String, val cost: Int)

/** Acquisto fatto nel negozio. */
data class Purchase(val name: String, val cost: Int, val at: Long)

/** Salva l'elenco delle abitudini (usato anche dal ricevitore, a app chiusa). */
fun saveHabits(sp: SharedPreferences, list: List<Habit>) {
    val arr = JSONArray()
    for (h in list) arr.put(h.toJson())
    sp.edit().putString("habits", arr.toString()).apply()
}

/**
 * Segna come completata un'abitudine direttamente nei dati salvati e assegna l'eventuale gettone premio.
 * Serve quando il timer finisce con l'app chiusa. Ritorna i gettoni guadagnati.
 */
fun completeInStorage(sp: SharedPreferences, id: Long, day: Long): Int {
    val list = ArrayList(loadHabits(sp))
    val i = list.indexOfFirst { it.id == id }
    if (i < 0) return 0
    var h = list[i]
    if (!h.isDone(day)) {
        val nl = HashMap(h.log)
        nl[day] = h.target
        h = h.copy(log = nl)
    }
    var gain = 0
    if (h.rewardEvery > 0) {
        val should = h.rewardCount(LocalDate.now().toEpochDay()) / h.rewardEvery
        if (should > h.awarded) {
            gain = should - h.awarded
            h = h.copy(awarded = should)
        }
    }
    list[i] = h
    saveHabits(sp, list)
    if (gain > 0) sp.edit().putInt("tokens", sp.getInt("tokens", 0) + gain).apply()
    return gain
}

class MainVM(app: Application) : AndroidViewModel(app) {
    private val sp = app.getSharedPreferences("mai_app", Context.MODE_PRIVATE)

    // L'intro vive nel ViewModel cosi' la rotazione non la riavvia.
    var introDone by mutableStateOf(false)

    val habits = mutableStateListOf<Habit>()
    var dark by mutableStateOf(sp.getBoolean("dark", false))
    var lang by mutableIntStateOf(sp.getInt("lang", 0)) // 0 sistema, 1 italiano, 2 inglese
    var userName by mutableStateOf(sp.getString("name", "") ?: "")
    var selected by mutableLongStateOf(LocalDate.now().toEpochDay())
    var tab by mutableIntStateOf(0)
    var editorOpen by mutableStateOf(false)
    var editing by mutableStateOf<Habit?>(null)
    var notif by mutableStateOf(sp.getBoolean("notif", true))

    // Palette personalizzata
    var accentId by mutableIntStateOf(sp.getInt("acc", 0))
    var customAccent by mutableIntStateOf(sp.getInt("acc_c", 0xFF0E8F83.toInt()))
    var bgLight by mutableIntStateOf(sp.getInt("bg_l", 0))
    var bgDark by mutableIntStateOf(sp.getInt("bg_d", 0))

    // Pannello "Ho ceduto" per le abitudini Mai
    var slipHabit by mutableLongStateOf(-1L)
    var slipDay by mutableLongStateOf(0L)

    // Gettoni premio e negozio
    val rewards = mutableStateListOf<Reward>()
    val purchases = mutableStateListOf<Purchase>()
    var tokens by mutableIntStateOf(sp.getInt("tokens", 0))
    var rewardEvent by mutableIntStateOf(0) // gettoni appena guadagnati (per l'avviso a schermo)

    // Timer di completamento (un solo timer alla volta)
    var timerHabit by mutableLongStateOf(sp.getLong("t_habit", -1L))
    var timerDay by mutableLongStateOf(sp.getLong("t_day", 0L))
    var timerEnd by mutableLongStateOf(sp.getLong("t_end", 0L))
    var timerPausedLeft by mutableLongStateOf(sp.getLong("t_left", 0L))
    var timerRunning by mutableStateOf(sp.getBoolean("t_run", false))
    var timerDialog by mutableStateOf(false)
    var tick by mutableLongStateOf(System.currentTimeMillis())

    init {
        habits.addAll(loadHabits(sp))
        try {
            val a = JSONArray(sp.getString("rewards", "[]") ?: "[]")
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                rewards.add(Reward(o.getLong("id"), o.getString("name"), o.getInt("cost")))
            }
            val p = JSONArray(sp.getString("purchases", "[]") ?: "[]")
            for (i in 0 until p.length()) {
                val o = p.getJSONObject(i)
                purchases.add(Purchase(o.getString("name"), o.getInt("cost"), o.getLong("at")))
            }
        } catch (e: Exception) {
            // dati del negozio illeggibili: si riparte da vuoto
        }
        if (timerHabit != -1L && habits.none { it.id == timerHabit }) {
            timerHabit = -1L
            timerRunning = false
        }
        refreshRewards()
    }

    private fun persist() {
        val arr = JSONArray()
        for (h in habits) arr.put(h.toJson())
        sp.edit().putString("habits", arr.toString()).apply()
    }

    fun today(): Long = LocalDate.now().toEpochDay()

    /** Tocco sul segno di spunta: spunta/toglie, oppure aumenta il contatore se l'obiettivo e' > 1. */
    fun toggle(h: Habit, day: Long) {
        if (day > today()) return
        val i = habits.indexOfFirst { it.id == h.id }
        if (i < 0) return
        val cur = habits[i].count(day)
        val next = if (habits[i].target == 1) {
            if (cur >= 1) 0 else 1
        } else {
            if (cur >= habits[i].target) 0 else cur + 1
        }
        val nl = HashMap(habits[i].log)
        if (next == 0) nl.remove(day) else nl[day] = next
        habits[i] = habits[i].copy(log = nl)
        checkReward(i)
        persist()
    }

    fun saveHabit(h: Habit) {
        val i = habits.indexOfFirst { it.id == h.id }
        if (i >= 0) habits[i] = h else habits.add(h)
        persist()
        reschedule()
    }

    fun delete(id: Long) {
        habits.removeAll { it.id == id }
        if (timerHabit == id) timerClear()
        persist()
        reschedule()
    }

    fun openEditor(h: Habit?) {
        editing = h
        editorOpen = true
    }

    fun closeEditor() {
        editorOpen = false
    }

    fun updateDark(v: Boolean) {
        dark = v
        sp.edit().putBoolean("dark", v).apply()
    }

    fun updateLang(v: Int) {
        lang = v
        sp.edit().putInt("lang", v).apply()
    }

    fun updateName(v: String) {
        userName = v
        sp.edit().putString("name", v).apply()
    }

    fun updateNotif(v: Boolean) {
        notif = v
        sp.edit().putBoolean("notif", v).apply()
        val c = getApplication<Application>()
        if (v) Reminders.createChannel(c)
        Reminders.rescheduleAll(c)
    }

    /** Segna l'abitudine come completata per quel giorno (obiettivo raggiunto). */
    fun setDone(h: Habit, day: Long) {
        val i = habits.indexOfFirst { it.id == h.id }
        if (i < 0) return
        val nl = HashMap(habits[i].log)
        nl[day] = habits[i].target
        habits[i] = habits[i].copy(log = nl)
        checkReward(i)
        persist()
    }

    /** Tocco sul segno di spunta: apre il timer se l'abitudine lo usa, altrimenti spunta/toglie. */
    fun onCheck(h: Habit, day: Long) {
        if (day > today()) return
        if (h.avoid) {
            slipHabit = h.id
            slipDay = day
            return
        }
        if (!h.isDone(day) && h.useTimer && day == today()) {
            if (timerHabit != h.id || timerDay != day) {
                timerHabit = h.id
                timerDay = day
                timerRunning = false
                timerPausedLeft = h.minutes * 60_000L
                saveTimer()
            }
            timerDialog = true
        } else {
            toggle(h, day)
        }
    }

    private fun saveTimer() {
        sp.edit().putLong("t_habit", timerHabit).putLong("t_day", timerDay).putLong("t_end", timerEnd)
            .putLong("t_left", timerPausedLeft).putBoolean("t_run", timerRunning).apply()
    }

    fun timerHabitObj(): Habit? = habits.firstOrNull { it.id == timerHabit }

    fun timerLeft(): Long = if (timerRunning) maxOf(0L, timerEnd - tick) else timerPausedLeft

    fun timerStart() {
        tick = System.currentTimeMillis()
        timerEnd = tick + timerPausedLeft
        timerRunning = true
        saveTimer()
        // Allarme per avvisare e completare anche se l'app e' chiusa
        Reminders.scheduleTimer(getApplication<Application>(), timerHabit, timerDay, timerEnd)
    }

    fun timerPause() {
        tick = System.currentTimeMillis()
        timerPausedLeft = maxOf(0L, timerEnd - tick)
        timerRunning = false
        saveTimer()
        Reminders.cancelTimer(getApplication<Application>())
    }

    fun timerReset() {
        val h = timerHabitObj() ?: return
        timerRunning = false
        timerPausedLeft = h.minutes * 60_000L
        saveTimer()
        Reminders.cancelTimer(getApplication<Application>())
    }

    /** Timer finito oppure "Skip Timer": l'abitudine risulta completata. */
    fun timerFinish() {
        val h = timerHabitObj()
        if (h != null && !h.isDone(timerDay)) setDone(h, timerDay)
        timerClear()
    }

    fun timerClear() {
        timerHabit = -1L
        timerRunning = false
        timerPausedLeft = 0L
        timerDialog = false
        saveTimer()
        Reminders.cancelTimer(getApplication<Application>())
    }

    fun timerClose() {
        timerDialog = false
    }

    /** Chiamata di continuo mentre il timer gira: aggiorna l'ora e lo chiude se e' finito. */
    fun timerCheck() {
        // A app in background se ne occupa l'allarme (vedi Reminders.onTimerFinished)
        if (!timerRunning || !AppState.foreground) return
        tick = System.currentTimeMillis()
        if (timerEnd <= tick) timerFinish()
    }

    /** Ricarica i dati salvati: serve se qualcosa (es. il timer a app chiusa) li ha cambiati. */
    fun syncFromStorage() {
        val fresh = loadHabits(sp)
        habits.clear()
        habits.addAll(fresh)
        tokens = sp.getInt("tokens", 0)
        timerHabit = sp.getLong("t_habit", -1L)
        timerDay = sp.getLong("t_day", 0L)
        timerEnd = sp.getLong("t_end", 0L)
        timerPausedLeft = sp.getLong("t_left", 0L)
        timerRunning = sp.getBoolean("t_run", false)
        if (timerHabit == -1L) timerDialog = false
    }

    fun slipHabitObj(): Habit? = habits.firstOrNull { it.id == slipHabit }

    fun closeSlip() {
        slipHabit = -1L
    }

    /** Registra un cedimento nel giorno scelto dal pannello. */
    fun addSlip() {
        val i = habits.indexOfFirst { it.id == slipHabit }
        if (i >= 0 && slipDay <= today()) {
            val nl = HashMap(habits[i].log)
            nl[slipDay] = habits[i].count(slipDay) + 1
            habits[i] = habits[i].copy(log = nl)
            checkReward(i)
            persist()
        }
        closeSlip()
    }

    /** Toglie l'ultimo cedimento registrato in quel giorno. */
    fun removeSlip() {
        val i = habits.indexOfFirst { it.id == slipHabit }
        if (i >= 0) {
            val c = habits[i].count(slipDay)
            val nl = HashMap(habits[i].log)
            if (c <= 1) nl.remove(slipDay) else nl[slipDay] = c - 1
            habits[i] = habits[i].copy(log = nl)
            checkReward(i)
            persist()
        }
        closeSlip()
    }

    /** Ogni `rewardEvery` completamenti arriva 1 gettone. I gettoni gia' dati non si tolgono mai. */
    private fun checkReward(i: Int) {
        val h = habits[i]
        if (h.rewardEvery <= 0) return
        val should = h.rewardCount(today()) / h.rewardEvery
        if (should > h.awarded) {
            val gain = should - h.awarded
            habits[i] = h.copy(awarded = should)
            tokens += gain
            saveTokens()
            rewardEvent += gain
        }
    }

    /** Controlla i gettoni di tutte le abitudini (all'apertura e quando passa un giorno: i giorni senza cedere maturano da soli). */
    fun refreshRewards() {
        for (i in habits.indices) checkReward(i)
        persist()
    }

    private fun saveTokens() {
        sp.edit().putInt("tokens", tokens).apply()
    }

    private fun persistRewards() {
        val a = JSONArray()
        for (r in rewards) a.put(JSONObject().put("id", r.id).put("name", r.name).put("cost", r.cost))
        sp.edit().putString("rewards", a.toString()).apply()
    }

    private fun persistPurchases() {
        val a = JSONArray()
        for (p in purchases) a.put(JSONObject().put("name", p.name).put("cost", p.cost).put("at", p.at))
        sp.edit().putString("purchases", a.toString()).apply()
    }

    /** Aggiunge un premio (id < 0) oppure modifica quello esistente. */
    fun saveReward(id: Long, name: String, cost: Int) {
        val rid = if (id >= 0) id else System.currentTimeMillis()
        val r = Reward(rid, name.trim(), cost.coerceAtLeast(1))
        val i = if (id >= 0) rewards.indexOfFirst { it.id == id } else -1
        if (i >= 0) rewards[i] = r else rewards.add(r)
        persistRewards()
    }

    fun deleteReward(id: Long) {
        rewards.removeAll { it.id == id }
        persistRewards()
    }

    /** Compra un premio se i gettoni bastano. */
    fun buy(r: Reward): Boolean {
        if (tokens < r.cost) return false
        tokens -= r.cost
        purchases.add(0, Purchase(r.name, r.cost, System.currentTimeMillis()))
        while (purchases.size > 50) purchases.removeAt(purchases.size - 1)
        saveTokens()
        persistPurchases()
        return true
    }

    private fun reschedule() {
        Reminders.rescheduleAll(getApplication<Application>())
    }

    fun updateAccent(id: Int) {
        accentId = id
        sp.edit().putInt("acc", id).apply()
    }

    fun updateCustom(argb: Int) {
        customAccent = argb
        accentId = ACCENT_CUSTOM
        sp.edit().putInt("acc_c", argb).putInt("acc", ACCENT_CUSTOM).apply()
    }

    /** Cambia lo sfondo del tema attualmente in uso (chiaro o scuro). */
    fun updateBg(i: Int) {
        if (dark) {
            bgDark = i
            sp.edit().putInt("bg_d", i).apply()
        } else {
            bgLight = i
            sp.edit().putInt("bg_l", i).apply()
        }
    }

    fun resetPalette() {
        accentId = 0
        bgLight = 0
        bgDark = 0
        sp.edit().putInt("acc", 0).putInt("bg_l", 0).putInt("bg_d", 0).apply()
    }

    fun resetAll() {
        timerClear()
        habits.clear()
        userName = ""
        tokens = 0
        rewards.clear()
        purchases.clear()
        sp.edit().remove("habits").remove("name").remove("tokens").remove("rewards").remove("purchases").apply()
        reschedule()
    }
}
