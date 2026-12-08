package com.maiapp.app

import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun SettingRow(ic: Ic, title: String, value: String? = null, tint: Color = LocalPal.current.muted, titleColor: Color = LocalPal.current.text, onClick: (() -> Unit)? = null) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(18.dp)
    var m = Modifier.fillMaxWidth().clip(shape).background(pal.surface, shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Row(m.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        AppIcon(ic, tint, 22.dp)
        Spacer(Modifier.width(12.dp))
        Tx(title, 16.sp, color = titleColor, modifier = Modifier.weight(1f))
        if (value != null) Tx(value, 14.sp, color = pal.muted)
    }
}

@Composable
private fun StatTile(modifier: Modifier, value: String, label: String) {
    val pal = LocalPal.current
    SurfaceCard(modifier) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Tx(value, 24.sp, FontWeight.Bold, pal.accent, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Tx(label, 12.sp, color = pal.muted, align = TextAlign.Center)
        }
    }
}

/** Percentuale di completamento su un intervallo di giorni [from, to]. */
private fun rate(habits: List<Habit>, from: Long, to: Long): Int {
    var d = 0
    var t = 0
    var x = from
    while (x <= to) {
        val (a, b) = dayStats(habits, x)
        d += a
        t += b
        x++
    }
    return if (t == 0) 0 else (d * 100f / t).roundToInt()
}

@Composable
fun StatsScreen(vm: MainVM) {
    val pal = LocalPal.current
    val habits = vm.habits.toList()
    val today = LocalDate.now().toEpochDay()
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 40.dp)
    ) {
        ScreenTitle(l("Statistics", "Statistiche"))
        if (habits.isEmpty()) {
            SurfaceCard(Modifier.fillMaxWidth()) {
                Tx(l("Add a habit to see your statistics.", "Aggiungi un'abitudine per vedere le statistiche."), 15.sp, color = pal.muted)
            }
            return@Column
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(Modifier.weight(1f), "${rate(habits, today - 6, today)}%", l("Last 7 days", "Ultimi 7 giorni"))
            StatTile(Modifier.weight(1f), "${rate(habits, today - 29, today)}%", l("Last 30 days", "Ultimi 30 giorni"))
            StatTile(Modifier.weight(1f), (habits.maxOfOrNull { it.bestStreak(today) } ?: 0).toString(), l("Best streak", "Serie migliore"))
        }

        SectionLabel(l("Last 30 days", "Ultimi 30 giorni"))
        SurfaceCard(Modifier.fillMaxWidth()) {
            val fr = (0 until 30).map { dayFrac(habits, today - 29 + it) }
            Column {
                Canvas(Modifier.fillMaxWidth().height(120.dp)) {
                    val n = 30
                    val gap = 3.dp.toPx()
                    val bw = (size.width - gap * (n - 1)) / n
                    for (i in 0 until n) {
                        val x = i * (bw + gap)
                        drawRoundRect(pal.track, Offset(x, 0f), Size(bw, size.height), CornerRadius(bw / 2))
                        val f = fr[i] * grow.value
                        if (f > 0f) {
                            drawRoundRect(
                                if (fr[i] >= 1f) pal.accent else ringColor(fr[i], pal),
                                Offset(x, size.height * (1 - f)), Size(bw, size.height * f), CornerRadius(bw / 2)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Tx(l("30 days ago", "30 giorni fa"), 11.sp, color = pal.muted)
                    Tx(l("Today", "Oggi"), 11.sp, color = pal.muted)
                }
            }
        }

        SectionLabel(l("Streaks", "Serie per abitudine"))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (h in habits) {
                val color = HabitColors[h.color.coerceIn(0, HabitColors.size - 1)]
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.card, RoundedCornerShape(18.dp)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(color), contentAlignment = Alignment.Center) {
                        AppIcon(HabitIcons[h.icon.coerceIn(0, HabitIcons.size - 1)], Color.White, 24.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Tx(h.name, 16.sp, FontWeight.SemiBold, maxLines = 1)
                        Tx(
                            l("Current: ", "Attuale: ") + h.streak(today) + "  |  " + l("Best: ", "Migliore: ") + h.bestStreak(today),
                            13.sp, color = pal.muted, maxLines = 1
                        )
                    }
                    Tx("${rate(listOf(h), today - 29, today)}%", 16.sp, FontWeight.Bold, pal.accent)
                }
            }
        }
    }
}

@Composable
fun appFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalPal.current.accent,
    unfocusedBorderColor = LocalPal.current.outline,
    cursorColor = LocalPal.current.accent,
    focusedTextColor = LocalPal.current.text,
    unfocusedTextColor = LocalPal.current.text,
    focusedLabelColor = LocalPal.current.accent,
    unfocusedLabelColor = LocalPal.current.muted,
    errorBorderColor = LocalPal.current.negative
)

/** Profilo (nome e progressi): sta in cima alle Impostazioni. */
@Composable
fun ProfileSection(vm: MainVM) {
    val pal = LocalPal.current
    val habits = vm.habits.toList()
    val today = LocalDate.now().toEpochDay()
    val totalDone = habits.filter { !it.avoid }.sumOf { h -> h.log.count { (_, v) -> v >= h.target } }
    val cleanDays = habits.filter { it.avoid }.sumOf { it.cleanDays(today) }

    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(96.dp).clip(CircleShape).background(pal.accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                if (vm.userName.isBlank()) AppIcon(Ic.People, pal.accent, 44.dp)
                else Tx(vm.userName.trim().take(1).uppercase(), 40.sp, FontWeight.Bold, pal.accent)
            }
        }
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = vm.userName,
            onValueChange = { vm.updateName(it.take(24)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            label = { Tx(l("Your name", "Il tuo nome"), 14.sp, color = pal.muted) },
            colors = appFieldColors()
        )
        SectionLabel(l("Your progress", "I tuoi progressi"))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingRow(Ic.Check, l("Active habits", "Abitudini attive"), habits.size.toString(), pal.accent)
            SettingRow(Ic.Coin, l("Reward tokens", "Gettoni premio"), vm.tokens.toString(), pal.accent)
            SettingRow(Ic.Star, l("Habits completed (total)", "Completamenti totali"), totalDone.toString(), pal.accent)
            if (habits.any { it.avoid }) {
                SettingRow(Ic.Check, l("Days without slipping", "Giorni senza cedere"), cleanDays.toString(), pal.accent)
            }
            SettingRow(Ic.Chart, l("Best streak", "Serie più lunga"), (habits.maxOfOrNull { it.bestStreak(today) } ?: 0).toString() + " " + l("days", "giorni"), pal.accent)
            SettingRow(Ic.Chart, l("Last 30 days", "Ultimi 30 giorni"), "${rate(habits, today - 29, today)}%", pal.accent)
        }
    }
}

@Composable
fun SettingsScreen(vm: MainVM, requestNotif: () -> Unit) {
    val pal = LocalPal.current
    var confirmReset by remember { mutableStateOf(false) }
    val ctx = LocalContext.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 40.dp)
    ) {
        ScreenTitle(l("Settings", "Impostazioni"))

        ProfileSection(vm)
        Spacer(Modifier.height(14.dp))

        SurfaceCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingRow(Ic.Moon, l("Theme", "Tema"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(l("Light", "Chiaro"), !vm.dark) { vm.updateDark(false) }
                    Chip(l("Dark", "Scuro"), vm.dark) { vm.updateDark(true) }
                }
                Spacer(Modifier.height(2.dp))
                SettingRow(Ic.Globe, l("Language", "Lingua"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(l("System", "Sistema"), vm.lang == 0) { vm.updateLang(0) }
                    Chip("Italiano", vm.lang == 1) { vm.updateLang(1) }
                    Chip("English", vm.lang == 2) { vm.updateLang(2) }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        PaletteCard(vm)

        Spacer(Modifier.height(14.dp))
        SurfaceCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.surface, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon(Ic.Bell, pal.muted, 22.dp)
                    Spacer(Modifier.width(12.dp))
                    Tx(l("Reminders", "Promemoria"), 16.sp, modifier = Modifier.weight(1f))
                    AppSwitch(vm.notif) { v ->
                        vm.updateNotif(v)
                        if (v) requestNotif()
                    }
                }
                Tx(
                    l(
                        "You get a notification when each habit starts and, if it isn't completed, another one before it ends (as many minutes before as the habit takes). \"Never\" habits get an encouraging message at their set time.",
                        "Ricevi un avviso all'inizio di ogni abitudine e, se non è completata, un secondo avviso prima della fine (tanti minuti prima quanti ne richiede l'abitudine). Le abitudini «Mai» ricevono un messaggio di incoraggiamento all'orario scelto."
                    ),
                    13.sp, color = pal.muted
                )
                if (vm.notif && !NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
                    SettingRow(
                        Ic.Info,
                        l("Notifications are blocked in Android settings. Tap to open them.", "Le notifiche sono bloccate nelle impostazioni di Android. Tocca per aprirle."),
                        tint = pal.negative, titleColor = pal.negative
                    ) {
                        ctx.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SurfaceCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingRow(Ic.Lock, l("Your data stays on this phone", "I dati restano su questo telefono"))
                SettingRow(Ic.Info, l("Version", "Versione"), "1.0")
                SettingRow(
                    Ic.Trash, l("Delete all data", "Cancella tutti i dati"),
                    tint = pal.negative, titleColor = pal.negative
                ) { confirmReset = true }
            }
        }

        Spacer(Modifier.height(28.dp))
        Tx(l("An app made by ", "Un'app creata da ") + DEV_NAME, 12.sp, color = pal.muted, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(4.dp))
        Tx("(c) 2026 $DEV_NAME", 12.sp, color = pal.muted, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = pal.card,
            title = { Tx(l("Delete all data?", "Cancellare tutti i dati?"), 18.sp, FontWeight.Bold) },
            text = {
                Tx(
                    l("All habits and progress will be removed from this phone. This cannot be undone.",
                        "Tutte le abitudini e i progressi saranno eliminati da questo telefono. L'operazione non si può annullare."),
                    15.sp, color = pal.muted
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.resetAll(); confirmReset = false }) {
                    Tx(l("Delete", "Elimina"), 15.sp, FontWeight.SemiBold, pal.negative)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Tx(l("Cancel", "Annulla"), 15.sp, color = pal.muted) }
            }
        )
    }
}
