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
 * slot  = 0 mattina, 1 pomeriggio, 2 sera, 3 notte
 * log   = giorno (epochDay) -> quante volte e' stata fatta quel giorno
 */
data class Habit(
    val id: Long,
    val name: String,
    val icon: Int,
    val color: Int,
    val minutes: Int,
    val slot: Int,
    val target: Int,
    val days: Int,
    val created: Long,
    val log: Map<Long, Int> = emptyMap(),
    val timer: Boolean = false,
    /** Minuti dalla mezzanotte dell'ora della notifica; -1 = quella predefinita dello slot. */
    val notifyAt: Int = -1,
    /** 0 = da completare, 1 = "Mai" (da evitare): in questo caso il log conta i cedimenti. */
    val type: Int = 0
)

val Habit.avoid: Boolean get() = type == 1

/** Il timer e' attivo solo per abitudini semplici (obiettivo 1) con una durata. */
val Habit.useTimer: Boolean get() = timer && target == 1 && minutes > 0

/** Orario predefinito della notifica (minuti dalla mezzanotte): 0 mattina, 1 pomeriggio, 2 sera, 3 notte, 4 tutto il giorno. */
fun defaultNotifyMinutes(slot: Int): Int = when (slot) {
    0 -> 10 * 60
    1 -> 17 * 60
    2 -> 21 * 60
    3 -> 0
    else -> 20 * 60
}

fun Habit.notifyMinutes(): Int = if (notifyAt >= 0) notifyAt else defaultNotifyMinutes(slot)

/** Giorno da controllare quando arriva la notifica: per la notte dopo mezzanotte e' il giorno appena finito. */
fun Habit.evalDay(today: Long): Long = if (slot == 3 && notifyMinutes() < 6 * 60) today - 1 else today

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
        .put("minutes", minutes).put("slot", slot).put("target", target)
        .put("days", days).put("created", created).put("log", lo).put("timer", timer).put("notifyAt", notifyAt).put("type", type)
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
    return Habit(
        id = o.getLong("id"),
        name = o.getString("name"),
        icon = o.optInt("icon", 0),
        color = o.optInt("color", 0),
        minutes = o.optInt("minutes", 0),
        slot = o.optInt("slot", 0),
        target = o.optInt("target", 1).coerceAtLeast(1),
        days = o.optInt("days", 127),
        created = o.optLong("created", LocalDate.now().toEpochDay()),
        log = m,
        timer = o.optBoolean("timer", false),
        notifyAt = o.optInt("notifyAt", -1),
        type = o.optInt("type", 0)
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
        if (timerHabit != -1L && habits.none { it.id == timerHabit }) {
            timerHabit = -1L
            timerRunning = false
        }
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
    }

    fun timerPause() {
        tick = System.currentTimeMillis()
        timerPausedLeft = maxOf(0L, timerEnd - tick)
        timerRunning = false
        saveTimer()
    }

    fun timerReset() {
        val h = timerHabitObj() ?: return
        timerRunning = false
        timerPausedLeft = h.minutes * 60_000L
        saveTimer()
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
    }

    fun timerClose() {
        timerDialog = false
    }

    /** Chiamata di continuo mentre il timer gira: aggiorna l'ora e lo chiude se e' finito. */
    fun timerCheck() {
        if (!timerRunning) return
        tick = System.currentTimeMillis()
        if (timerEnd <= tick) timerFinish()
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
            persist()
        }
        closeSlip()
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
        sp.edit().remove("habits").remove("name").apply()
        reschedule()
    }
}
