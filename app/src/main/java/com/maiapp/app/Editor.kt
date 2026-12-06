package com.maiapp.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun EditorScreen(vm: MainVM) {
    val pal = LocalPal.current
    val h0 = vm.editing
    var name by remember { mutableStateOf(h0?.name ?: "") }
    var icon by remember { mutableIntStateOf(h0?.icon ?: 0) }
    var color by remember { mutableIntStateOf(h0?.color ?: 0) }
    var minutes by remember { mutableIntStateOf(h0?.minutes ?: 10) }
    var slot by remember { mutableIntStateOf(h0?.slot ?: 0) }
    var target by remember { mutableIntStateOf(h0?.target ?: 1) }
    var days by remember { mutableIntStateOf(h0?.days ?: 127) }
    var timer by remember { mutableStateOf(h0?.timer ?: false) }
    var notifyAt by remember { mutableIntStateOf(h0?.notifyAt ?: -1) }
    var avoid by remember { mutableStateOf(h0?.avoid ?: false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val canSave = name.isNotBlank() && days != 0
    val habitColor = HabitColors[color.coerceIn(0, HabitColors.size - 1)]

    Column(
        Modifier
            .fillMaxSize()
            .background(pal.bg)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .statusBarsPadding()
            .imePadding()
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { vm.closeEditor() }, contentAlignment = Alignment.Center) {
                AppIcon(Ic.Back, pal.text, 24.dp)
            }
            Spacer(Modifier.width(4.dp))
            Tx(
                if (h0 == null) l("New habit", "Nuova abitudine") else l("Edit habit", "Modifica abitudine"),
                24.sp, FontWeight.Bold, maxLines = 1
            )
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                label = { Tx(l("Habit name", "Nome dell'abitudine"), 14.sp, color = pal.muted) },
                colors = appFieldColors()
            )

            SectionLabel(l("Type", "Tipo"))
            if (h0 == null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(l("To complete", "Da completare"), !avoid, Modifier.weight(1f)) {
                        avoid = false
                        if (slot == 4) slot = 0
                    }
                    Chip(l("Never (avoid)", "Mai (da evitare)"), avoid, Modifier.weight(1f)) {
                        avoid = true
                        slot = 4
                    }
                }
            } else {
                Tx(if (avoid) l("Never (avoid)", "Mai (da evitare)") else l("To complete", "Da completare"), 15.sp, color = pal.muted)
            }
            Spacer(Modifier.height(6.dp))
            Tx(
                if (avoid) l("Always active: tap \"I slipped\" when it happens.", "Sempre attiva: tocca \"Ho ceduto\" quando succede.")
                else l("Mark it as done every day.", "Segnala ogni giorno che l'hai fatta."),
                12.sp, color = pal.muted
            )

            SectionLabel(l("Icon", "Icona"))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in HabitIcons.indices.chunked(6)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in row) {
                            val on = i == icon
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                                    .background(if (on) habitColor else pal.surface)
                                    .clickable { icon = i },
                                contentAlignment = Alignment.Center
                            ) { AppIcon(HabitIcons[i], if (on) Color.White else pal.muted, 26.dp) }
                        }
                    }
                }
            }

            SectionLabel(l("Colour", "Colore"))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in HabitColors.indices) {
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(HabitColors[i]).clickable { color = i },
                        contentAlignment = Alignment.Center
                    ) { if (i == color) AppIcon(Ic.Check, Color.White, 18.dp, 2.6f) }
                }
            }

            SectionLabel(l("Time of day", "Momento della giornata"))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0..2) Chip(slotName(i), slot == i, Modifier.weight(1f), compact = true) { slot = i }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip(slotName(3), slot == 3, Modifier.weight(1f), compact = true) { slot = 3 }
                Chip(slotName(4), slot == 4, Modifier.weight(2f), compact = true) { slot = 4 }
            }

            SectionLabel(l("Notification time", "Orario della notifica"))
            val customTime = notifyAt >= 0
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.surface).padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(Ic.Bell, pal.muted, 22.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Tx(l("Custom time", "Orario personalizzato"), 16.sp)
                        Spacer(Modifier.height(2.dp))
                        Tx(
                            if (customTime) {
                                if (avoid) (l("Message at ", "Messaggio alle ") + fmtHM(notifyAt)) else (l("Reminder at ", "Promemoria alle ") + fmtHM(notifyAt) + l(" if not completed.", " se non completata."))
                            } else {
                                l("Default: ", "Predefinito: ") + fmtHM(defaultNotifyMinutes(slot))
                            },
                            12.sp, color = pal.muted
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    AppSwitch(customTime) { on -> notifyAt = if (on) defaultNotifyMinutes(slot) else -1 }
                }
                if (customTime) {
                    Spacer(Modifier.height(10.dp))
                    Tx(
                        fmtHM(notifyAt), 36.sp, FontWeight.Bold, pal.accent,
                        modifier = Modifier.fillMaxWidth(),
                        align = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Tx(l("Hour", "Ora"), 12.sp, color = pal.muted)
                    Slider(
                        value = (notifyAt / 60).toFloat(),
                        onValueChange = { notifyAt = it.roundToInt() * 60 + notifyAt % 60 },
                        valueRange = 0f..23f,
                        steps = 22,
                        colors = SliderDefaults.colors(thumbColor = pal.accent, activeTrackColor = pal.accent, inactiveTrackColor = pal.track)
                    )
                    Tx(l("Minutes", "Minuti"), 12.sp, color = pal.muted)
                    Slider(
                        value = (notifyAt % 60).toFloat(),
                        onValueChange = { notifyAt = (notifyAt / 60) * 60 + (it / 5f).roundToInt() * 5 },
                        valueRange = 0f..55f,
                        steps = 10,
                        colors = SliderDefaults.colors(thumbColor = pal.accent, activeTrackColor = pal.accent, inactiveTrackColor = pal.track)
                    )
                }
            }

            SectionLabel(l("Days", "Giorni"))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0..6) {
                    val on = ((days shr i) and 1) == 1
                    Chip(dayShort(i), on, Modifier.weight(1f), compact = true) { days = days xor (1 shl i) }
                }
            }

            if (!avoid) {
            SectionLabel(l("Daily goal (times)", "Obiettivo giornaliero (volte)"))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(pal.surface).clickable { if (target > 1) target-- },
                    contentAlignment = Alignment.Center
                ) { Tx("-", 22.sp, FontWeight.Bold) }
                Tx(target.toString(), 24.sp, FontWeight.Bold, modifier = Modifier.width(64.dp), align = androidx.compose.ui.text.style.TextAlign.Center)
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(pal.accent).clickable { if (target < 50) target++ },
                    contentAlignment = Alignment.Center
                ) { Tx("+", 22.sp, FontWeight.Bold, pal.onAccent) }
            }
            Spacer(Modifier.height(6.dp))
            Tx(
                l("1 = simple check. Use more for things like 8 glasses of water.", "1 = semplice spunta. Usa un numero maggiore per cose come 8 bicchieri d'acqua."),
                13.sp, color = pal.muted
            )

            SectionLabel(l("Duration (minutes)", "Durata (minuti)"))
            OutlinedTextField(
                value = minutes.toString(),
                onValueChange = { s -> minutes = s.filter { c -> c.isDigit() }.take(3).toIntOrNull() ?: 0 },
                modifier = Modifier.width(140.dp),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = appFieldColors()
            )
            Slider(
                value = minutes.coerceIn(0, 180).toFloat(),
                onValueChange = { minutes = (it / 5f).roundToInt() * 5 },
                valueRange = 0f..180f,
                colors = SliderDefaults.colors(
                    thumbColor = pal.accent, activeTrackColor = pal.accent, inactiveTrackColor = pal.track
                )
            )

            SectionLabel("Timer")
            val timerOk = target == 1 && minutes > 0
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.surface).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon(Ic.Timer, pal.muted, 22.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Tx(l("Complete with a timer", "Completa con timer"), 16.sp)
                    Spacer(Modifier.height(2.dp))
                    Tx(
                        if (timerOk) l(
                            "Tapping the check starts a countdown of the set duration. Skip Timer marks it done right away.",
                            "Toccando la spunta parte il conto alla rovescia della durata impostata. Skip Timer la segna subito come completata."
                        ) else l(
                            "Needs a duration above 0 and a daily goal of 1.",
                            "Richiede una durata maggiore di 0 e obiettivo giornaliero 1."
                        ),
                        12.sp, color = pal.muted
                    )
                }
                Spacer(Modifier.width(8.dp))
                AppSwitch(timer && timerOk, timerOk) { timer = it }
            }

            }

            if (h0 != null) {
                Spacer(Modifier.height(18.dp))
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.5.dp, pal.negative)
                ) { Tx(l("Delete habit", "Elimina abitudine"), 16.sp, FontWeight.SemiBold, pal.negative) }
            }
        }

        // Barra fissa in basso: Annulla / Salva
        Row(
            Modifier.fillMaxWidth().background(pal.bg).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { vm.closeEditor() },
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.5.dp, pal.outline)
            ) { Tx(l("Discard", "Annulla"), 16.sp, FontWeight.SemiBold) }
            Button(
                onClick = {
                    vm.saveHabit(
                        Habit(
                            id = h0?.id ?: System.currentTimeMillis(),
                            name = name.trim(), icon = icon, color = color, minutes = if (avoid) 0 else minutes,
                            slot = slot, target = if (avoid) 1 else target, days = days,
                            created = h0?.created ?: LocalDate.now().toEpochDay(),
                            log = h0?.log ?: emptyMap(),
                            timer = !avoid && timer && target == 1 && minutes > 0,
                            notifyAt = notifyAt,
                            type = if (avoid) 1 else 0
                        )
                    )
                    vm.closeEditor()
                },
                enabled = canSave,
                modifier = Modifier.weight(1.4f).height(54.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = pal.accent, contentColor = pal.onAccent,
                    disabledContainerColor = pal.track, disabledContentColor = pal.muted
                )
            ) { Tx(l("Save", "Salva"), 16.sp, FontWeight.SemiBold, if (canSave) pal.onAccent else pal.muted) }
        }
    }

    if (confirmDelete && h0 != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = pal.card,
            title = { Tx(l("Delete this habit?", "Eliminare questa abitudine?"), 18.sp, FontWeight.Bold) },
            text = { Tx(l("Its history will be removed too.", "Verrà eliminato anche il suo storico."), 15.sp, color = pal.muted) },
            confirmButton = {
                TextButton(onClick = { vm.delete(h0.id); confirmDelete = false; vm.closeEditor() }) {
                    Tx(l("Delete", "Elimina"), 15.sp, FontWeight.SemiBold, pal.negative)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Tx(l("Cancel", "Annulla"), 15.sp, color = pal.muted) }
            }
        )
    }
}
