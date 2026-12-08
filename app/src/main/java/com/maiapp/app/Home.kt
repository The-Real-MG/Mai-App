package com.maiapp.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.roundToInt

fun ringColor(f: Float, pal: Palette): Color = when {
    f >= 1f -> pal.accent
    f >= 0.5f -> pal.warn
    else -> Color(0xFFF08A3C)
}

@Composable
fun dateText(day: Long): String {
    val d = LocalDate.ofEpochDay(day)
    val ita = LocalItalian.current
    val dow = d.dayOfWeek.value - 1
    val dn = if (ita) DAYS_FULL_IT[dow] else DAYS_FULL_EN[dow]
    val mn = if (ita) MONTHS_IT[d.monthValue - 1] else MONTHS_EN[d.monthValue - 1]
    return "$dn, ${d.dayOfMonth} $mn"
}

/** Anello di avanzamento (usato nella barra dei giorni e nella panoramica). */
@Composable
fun Ring(frac: Float, color: Color, dia: Dp, stroke: Dp, label: String? = null, labelSize: Int = 10) {
    val pal = LocalPal.current
    val anim by animateFloatAsState(frac, tween(600), label = "ring")
    Box(Modifier.size(dia), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val tl = Offset(sw / 2, sw / 2)
            val sz = Size(this.size.width - sw, this.size.height - sw)
            drawArc(pal.track, 0f, 360f, false, topLeft = tl, size = sz, style = Stroke(sw))
            if (anim > 0.001f) {
                drawArc(color, -90f, 360f * anim.coerceAtMost(1f), false, topLeft = tl, size = sz, style = Stroke(sw, cap = StrokeCap.Round))
            }
        }
        if (label != null) Tx(label, labelSize.sp, FontWeight.Bold)
    }
}

@Composable
fun HomeScreen(vm: MainVM) {
    val pal = LocalPal.current
    val today = LocalDate.now().toEpochDay()
    val sel = vm.selected
    val monday = sel - (LocalDate.ofEpochDay(sel).dayOfWeek.value - 1)
    val habits = vm.habits.toList()
    val dayHabits = habits.filter { it.applies(sel) }.sortedBy { it.startMin }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 150.dp)
    ) {
        // Intestazione: avatar, saluto e data
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(pal.accent.copy(alpha = 0.15f))
                    .border(2.dp, pal.card, CircleShape)
                    .clickable { vm.tab = 3 },
                contentAlignment = Alignment.Center
            ) {
                if (vm.userName.isBlank()) AppIcon(Ic.People, pal.accent, 28.dp)
                else Tx(vm.userName.trim().take(1).uppercase(), 24.sp, FontWeight.Bold, pal.accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Tx(l("Welcome,", "Benvenuto,"), 18.sp, maxLines = 1)
                Tx(if (vm.userName.isBlank()) l("friend!", "amico!") else vm.userName.trim() + "!", 24.sp, FontWeight.Bold, maxLines = 1)
            }
            Column(Modifier.width(130.dp), horizontalAlignment = Alignment.End) {
                Tx(dateText(sel), 14.sp, FontWeight.Bold, align = TextAlign.End)
                Spacer(Modifier.height(6.dp))
                // Saldo gettoni premio: tocca per aprire il Negozio
                Row(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(pal.accent.copy(alpha = 0.15f))
                        .clickable { vm.tab = 2 }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(Ic.Coin, pal.accent, 16.dp)
                    Spacer(Modifier.width(4.dp))
                    Tx(vm.tokens.toString(), 14.sp, FontWeight.Bold, pal.accent)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Barra dei giorni della settimana
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(20.dp).clickable { vm.selected = sel - 7 }, contentAlignment = Alignment.Center) {
                AppIcon(Ic.Back, pal.muted, 16.dp)
            }
            Row(Modifier.weight(1f)) {
                for (i in 0..6) {
                    val d = monday + i
                    DayCell(
                        Modifier.weight(1f), dayShort(i), LocalDate.ofEpochDay(d).dayOfMonth,
                        d == sel, d > today, dayFrac(habits, d), dayStats(habits, d).second > 0
                    ) { vm.selected = d }
                }
            }
            Box(Modifier.size(20.dp).clickable { vm.selected = sel + 7 }, contentAlignment = Alignment.Center) {
                AppIcon(Ic.Next, pal.muted, 16.dp)
            }
        }

        val todoHabits = dayHabits.filter { !it.avoid }
        val avoidHabits = dayHabits.filter { it.avoid }
        Spacer(Modifier.height(22.dp))
        if (todoHabits.isNotEmpty() || dayHabits.isEmpty()) {
            Tx(l("My Habits", "Le Mie Abitudini"), 22.sp, FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
        }

        if (dayHabits.isEmpty()) {
            SurfaceCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Tx(
                        if (habits.isEmpty()) l("No habits yet. Create your first one!", "Nessuna abitudine. Crea la tua prima!")
                        else l("No habits scheduled for this day.", "Nessuna abitudine prevista per questo giorno."),
                        15.sp, color = pal.muted, align = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { vm.openEditor(null) },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.onAccent)
                    ) { Tx(l("New habit", "Nuova abitudine"), 16.sp, FontWeight.SemiBold, pal.onAccent) }
                }
            }
        } else {
            if (todoHabits.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (h in todoHabits) HabitRow(vm, h, sel, today)
                }
            }
            if (avoidHabits.isNotEmpty()) {
                if (todoHabits.isNotEmpty()) Spacer(Modifier.height(20.dp))
                Tx(l("To avoid", "Da evitare"), 22.sp, FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (h in avoidHabits) HabitRow(vm, h, sel, today)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        WeekOverview(habits, monday, sel, today)
    }
}

@Composable
private fun DayCell(
    modifier: Modifier, label: String, num: Int, selected: Boolean, future: Boolean,
    frac: Float, hasHabits: Boolean, onClick: () -> Unit
) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(16.dp)
    val base = if (selected) {
        modifier
            .shadow(if (pal.dark) 0.dp else 4.dp, shape, clip = false, ambientColor = Color.Black.copy(0.10f), spotColor = Color.Black.copy(0.10f))
            .background(pal.card, shape)
    } else modifier
    Column(
        base.clip(shape).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Tx(label, 13.sp, if (selected) FontWeight.Bold else FontWeight.Normal, if (selected) pal.text else pal.muted, maxLines = 1)
        Tx(num.toString(), 17.sp, if (selected) FontWeight.Bold else FontWeight.Normal)
        Spacer(Modifier.height(6.dp))
        val f = if (future || !hasHabits) 0f else frac
        val pct = (f * 100).roundToInt()
        Ring(
            f, if (selected) pal.accent else ringColor(f, pal), 34.dp, 4.dp,
            if (f > 0f && f < 1f) "$pct%" else null, 9
        )
    }
}

@Composable
private fun HabitRow(vm: MainVM, h: Habit, day: Long, today: Long) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(20.dp)
    val color = HabitColors[h.color.coerceIn(0, HabitColors.size - 1)]
    val cnt = h.count(day)
    val done = h.isDone(day)
    val range = fmtHM(h.startMin) + "-" + fmtHM(h.endMin)
    val baseSubtitle = if (h.avoid) {
        if (cnt > 0) l("Slips: ", "Cedimenti: ") + cnt else l("Never", "Mai")
    } else if (h.target > 1) {
        l("Progress: ", "Progresso: ") + "$cnt/${h.target}" + " | " + range
    } else {
        range + (if (h.minutes > 0) " | ${h.minutes} min" else "")
    }
    val timing = vm.timerHabit == h.id && vm.timerDay == day && !done &&
        (vm.timerRunning || vm.timerPausedLeft < h.minutes * 60_000L)
    val shownSubtitle = if (timing) fmtTime(vm.timerLeft()) + " " + l("left", "rimanenti") else baseSubtitle
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(if (pal.dark) 0.dp else 4.dp, shape, clip = false, ambientColor = Color.Black.copy(0.10f), spotColor = Color.Black.copy(0.10f))
            .background(pal.card, shape)
            .clip(shape)
            .clickable { vm.openEditor(h) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(color), contentAlignment = Alignment.Center) {
            AppIcon(HabitIcons[h.icon.coerceIn(0, HabitIcons.size - 1)], Color.White, 30.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Tx(h.name, 17.sp, FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Tx(shownSubtitle, 12.sp, color = if (h.avoid && cnt > 0) pal.negative else pal.muted, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(8.dp))
                Tx(l("Streak: ", "Streak: ") + h.streak(today) + " " + l("days", "giorni"), 12.sp, color = pal.muted, maxLines = 1)
            }
        }
        if (h.avoid) {
            AvoidCircle(cnt) { vm.onCheck(h, day) }
        } else {
            CheckCircle(if (h.target > 0) cnt.toFloat() / h.target else 0f, done) { vm.onCheck(h, day) }
        }
    }
}

@Composable
private fun CheckCircle(frac: Float, done: Boolean, onClick: () -> Unit) {
    val pal = LocalPal.current
    val s by animateFloatAsState(
        if (done) 1f else 0.9f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "check"
    )
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(34.dp).scale(s).clip(CircleShape).background(if (done) pal.accent else pal.outline),
            contentAlignment = Alignment.Center
        ) {
            if (!done && frac > 0f) {
                Canvas(Modifier.fillMaxSize()) {
                    val sw = 3.dp.toPx()
                    drawArc(
                        pal.accent, -90f, 360f * frac, false,
                        topLeft = Offset(sw / 2, sw / 2),
                        size = Size(this.size.width - sw, this.size.height - sw),
                        style = Stroke(sw, cap = StrokeCap.Round)
                    )
                }
            }
            AppIcon(Ic.Check, if (done) pal.onAccent else Color.White, 20.dp, 2.4f)
        }
    }
}

/** Indicatore delle abitudini "Mai": scudo = attiva, X rossa = ha ceduto. */
@Composable
private fun AvoidCircle(slips: Int, onClick: () -> Unit) {
    val pal = LocalPal.current
    val fill by animateColorAsState(if (slips > 0) pal.negative else pal.accent, tween(300), label = "avoid")
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
            if (slips > 0) AppIcon(Ic.Close, Color.White, 20.dp, 2.4f) else AppIcon(Ic.Shield, pal.onAccent, 20.dp, 2.2f)
        }
    }
}

@Composable
private fun WeekOverview(habits: List<Habit>, monday: Long, sel: Long, today: Long) {
    val pal = LocalPal.current
    val (done, total) = dayStats(habits, sel)
    val selFrac = if (total == 0) 0f else done.toFloat() / total
    SurfaceCard(Modifier.fillMaxWidth()) {
        Column {
            Tx(l("Week Overview", "Panoramica della Settimana"), 18.sp, FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (i in 0..6) {
                        val d = monday + i
                        val f = if (d > today) 0f else dayFrac(habits, d)
                        val isSel = d == sel
                        val anim by animateFloatAsState(f, tween(700), label = "bar")
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.height(14.dp), contentAlignment = Alignment.Center) {
                                if (isSel && f > 0f) Tx("${(f * 100).roundToInt()}%", 10.sp, FontWeight.Bold, maxLines = 1)
                            }
                            Box(
                                Modifier.width(20.dp).height(100.dp).clip(RoundedCornerShape(8.dp)).background(pal.track),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    Modifier.fillMaxWidth().fillMaxHeight(anim.coerceIn(0f, 1f))
                                        .background(if (isSel) pal.accent else ringColor(f, pal))
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Tx(dayShort(i), 11.sp, if (isSel) FontWeight.Bold else FontWeight.Normal, if (isSel) pal.text else pal.muted, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.width(104.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Ring(selFrac, pal.accent, 88.dp, 9.dp, "${(selFrac * 100).roundToInt()}%", 20)
                    Spacer(Modifier.height(8.dp))
                    Tx(
                        l("Habits Completed", "Abitudini Completate"), 11.sp,
                        color = pal.muted, align = TextAlign.Center
                    )
                    Tx(
                        (if (sel == today) l("Today: ", "Oggi: ") else l("Day: ", "Giorno: ")) + done + l(" of ", " di ") + total,
                        11.sp, FontWeight.SemiBold, pal.muted, align = TextAlign.Center
                    )
                }
            }
        }
    }
}
