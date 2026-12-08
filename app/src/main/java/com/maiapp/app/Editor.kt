package com.maiapp.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.roundToInt

/** Orario a cursori: ora (0-23) e minuti (a passi di 5). */
@Composable
private fun TimeField(label: String, value: Int, onChange: (Int) -> Unit) {
    val pal = LocalPal.current
    val colors = SliderDefaults.colors(thumbColor = pal.accent, activeTrackColor = pal.accent, inactiveTrackColor = pal.track)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.surface).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Tx(label, 15.sp, FontWeight.SemiBold, pal.muted, Modifier.weight(1f))
            Tx(fmtHM(value), 30.sp, FontWeight.Bold, pal.accent)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Tx(l("Hour", "Ora"), 12.sp, color = pal.muted)
                Slider(
                    value = (value / 60).toFloat(),
                    onValueChange = { onChange(it.roundToInt() * 60 + value % 60) },
                    valueRange = 0f..23f,
                    steps = 22,
                    colors = colors
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Tx(l("Minutes", "Minuti"), 12.sp, color = pal.muted)
                Slider(
                    value = (value % 60).toFloat(),
                    onValueChange = { onChange((value / 60) * 60 + (it / 5f).roundToInt() * 5) },
                    valueRange = 0f..55f,
                    steps = 10,
                    colors = colors
                )
            }
        }
    }
}

@Composable
fun EditorScreen(vm: MainVM) {
    val pal = LocalPal.current
    val h0 = vm.editing
    var name by remember { mutableStateOf(h0?.name ?: "") }
    var icon by remember { mutableIntStateOf(h0?.icon ?: 0) }
    var color by remember { mutableIntStateOf(h0?.color ?: 0) }
    var minutes by remember { mutableIntStateOf(h0?.minutes ?: 10) }
    var target by remember { mutableIntStateOf(h0?.target ?: 1) }
    var days by remember { mutableIntStateOf(h0?.days ?: 127) }
    var timer by remember { mutableStateOf(h0?.timer ?: false) }
    var avoid by remember { mutableStateOf(h0?.avoid ?: false) }
    var startMin by remember { mutableIntStateOf(h0?.startMin ?: 9 * 60) }
    var endMin by remember { mutableIntStateOf(h0?.endMin ?: 10 * 60) }
    var reward by remember { mutableIntStateOf(h0?.rewardEvery ?: 7) }
    var confirmDelete by remember { mutableStateOf(false) }
    val timeOk = avoid || endMin > startMin
    val canSave = name.isNotBlank() && days != 0 && timeOk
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
                        if (avoid) {
                            avoid = false
                            startMin = 9 * 60
                            endMin = 10 * 60
                        }
                    }
                    Chip(l("Never (avoid)", "Mai (da evitare)"), avoid, Modifier.weight(1f)) {
                        if (!avoid) {
                            avoid = true
                            startMin = 20 * 60
                        }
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

            // Orario "a calendario": inizio e fine
            if (avoid) {
                SectionLabel(l("Message time", "Orario del messaggio"))
                TimeField(l("Encouragement at", "Messaggio di incoraggiamento alle"), startMin) { startMin = it }
                Spacer(Modifier.height(6.dp))
                Tx(
                    l("You get a short message at this time, only if you haven't slipped today.", "Ricevi un breve messaggio a quest'ora, solo se oggi non hai ceduto."),
                    12.sp, color = pal.muted
                )
            } else {
                SectionLabel(l("Schedule", "Orario"))
                TimeField(l("Start", "Inizio"), startMin) {
                    startMin = it
                    if (endMin <= it) endMin = minOf(it + maxOf(minutes, 30), 1439)
                }
                Spacer(Modifier.height(8.dp))
                TimeField(l("End", "Fine"), endMin) { endMin = it }
                Spacer(Modifier.height(6.dp))
                val last = if (endMin - minutes > startMin) endMin - minutes else null
                if (!timeOk) {
                    Tx(l("The end must be after the start.", "La fine deve essere dopo l'inizio."), 12.sp, color = pal.negative)
                } else {
                    Tx(
                        l("You'll be notified at ", "Ti avviso alle ") + fmtHM(startMin) +
                            (if (last != null) {
                                l(" and, if it's not completed, at ", " e, se non è completata, alle ") + fmtHM(last) +
                                    (if (minutes > 0) l(" ($minutes min before the end).", " ($minutes min prima della fine).") else l(" (at the end).", " (alla fine)."))
                            } else {
                                "."
                            }),
                        12.sp, color = pal.muted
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
                    Tx(target.toString(), 24.sp, FontWeight.Bold, modifier = Modifier.width(64.dp), align = TextAlign.Center)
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

                SectionLabel(l("Reward token", "Gettone premio"))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(pal.surface).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(Ic.Coin, pal.accent, 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Tx(
                            if (avoid) l("Token every (days without slipping)", "Gettone ogni (giorni senza cedere)")
                            else l("Token every (days completed)", "Gettone ogni (giorni completati)"),
                            16.sp, modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = if (reward == 0) "" else reward.toString(),
                            onValueChange = { s -> reward = s.filter { c -> c.isDigit() }.take(3).toIntOrNull() ?: 0 },
                            modifier = Modifier.width(90.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            placeholder = { Tx("0", 15.sp, color = pal.muted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = appFieldColors()
                        )
                        Chip(l("Off", "No"), reward == 0, Modifier.weight(1f), compact = true) { reward = 0 }
                        for (n in listOf(3, 7, 14, 30)) {
                            Chip(n.toString(), reward == n, Modifier.weight(1f), compact = true) { reward = n }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Tx(
                        if (reward > 0 && avoid) l(
                            "Every $reward days without slipping you earn 1 reward token (counted at the end of each day).",
                            "Ogni $reward giorni senza cedere ricevi 1 gettone premio (conteggiato a fine giornata)."
                        ) else if (reward > 0) l(
                            "Every $reward days you complete this habit you earn 1 reward token.",
                            "Ogni $reward giorni in cui completi questa abitudine ricevi 1 gettone premio."
                        ) else l("No tokens for this habit.", "Nessun gettone per questa abitudine."),
                        12.sp, color = pal.muted
                    )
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
                    val base = Habit(
                        id = h0?.id ?: System.currentTimeMillis(),
                        name = name.trim(), icon = icon, color = color,
                        minutes = if (avoid) 0 else minutes,
                        target = if (avoid) 1 else target,
                        days = days,
                        created = h0?.created ?: LocalDate.now().toEpochDay(),
                        log = h0?.log ?: emptyMap(),
                        timer = !avoid && timer && target == 1 && minutes > 0,
                        type = if (avoid) 1 else 0,
                        startMin = startMin,
                        endMin = if (avoid) startMin else endMin,
                        rewardEvery = reward,
                        awarded = h0?.awarded ?: 0
                    )
                    // Se cambia "ogni quanti giorni", si riparte da qui: nessun gettone retroattivo.
                    val fixed = if (h0 != null && h0.rewardEvery != base.rewardEvery) {
                        base.copy(awarded = if (base.rewardEvery > 0) base.rewardCount(LocalDate.now().toEpochDay()) / base.rewardEvery else 0)
                    } else {
                        base
                    }
                    vm.saveHabit(fixed)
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
            text = { Tx(l("Its history will be removed too. Reward tokens already earned are kept.", "Verrà eliminato anche il suo storico. I gettoni premio già guadagnati restano."), 15.sp, color = pal.muted) },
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
