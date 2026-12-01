package com.maiapp.app

import android.app.Application
import android.content.Context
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
    val log: Map<Long, Int> = emptyMap()
)

fun Habit.count(day: Long): Int = log[day] ?: 0
fun Habit.isDone(day: Long): Boolean = count(day) >= target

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
        .put("days", days).put("created", created).put("log", lo)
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
        log = m
    )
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

    init {
        try {
            val arr = JSONArray(sp.getString("habits", "[]") ?: "[]")
            for (i in 0 until arr.length()) habits.add(habitFrom(arr.getJSONObject(i)))
        } catch (e: Exception) {
            habits.clear()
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
    }

    fun delete(id: Long) {
        habits.removeAll { it.id == id }
        persist()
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

    fun resetAll() {
        habits.clear()
        userName = ""
        sp.edit().remove("habits").remove("name").apply()
    }
}
