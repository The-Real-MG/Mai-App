package com.maiapp.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/** mm:ss (arrotonda per eccesso, cosi' non si vede 00:00 prima della fine). */
fun fmtTime(ms: Long): String {
    val s = ((ms + 999) / 1000).toInt().coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}

@Composable
fun TimerDialog(vm: MainVM) {
    val pal = LocalPal.current
    val h = vm.timerHabitObj()
    if (h == null) {
        LaunchedEffect(Unit) { vm.timerClear() }
        return
    }
    val total = h.minutes * 60_000L
    val left = vm.timerLeft()
    val frac = if (total > 0) (1f - left.toFloat() / total).coerceIn(0f, 1f) else 0f
    val running = vm.timerRunning

    Dialog(onDismissRequest = { vm.timerClose() }) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(pal.card)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(Ic.Timer, pal.accent, 22.dp)
                Spacer(Modifier.width(8.dp))
                Tx(h.name, 20.sp, FontWeight.Bold, maxLines = 1)
            }
            Spacer(Modifier.height(20.dp))
            Ring(frac, pal.accent, 210.dp, 14.dp, fmtTime(left), 44)
            Spacer(Modifier.height(24.dp))

            Button(
                onClick = { if (running) vm.timerPause() else vm.timerStart() },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.onAccent)
            ) {
                Tx(
                    when {
                        running -> l("Pause", "Pausa")
                        left < total -> l("Resume", "Riprendi")
                        else -> l("Start", "Avvia")
                    },
                    16.sp, FontWeight.SemiBold, pal.onAccent
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { vm.timerFinish() },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.5.dp, pal.outline)
            ) { Tx("Skip Timer", 16.sp, FontWeight.SemiBold) }
            Spacer(Modifier.height(4.dp))
            Tx(
                l("Already done it? Skip Timer marks it as completed.", "L'hai già fatta? Skip Timer la segna come completata."),
                12.sp, color = pal.muted, align = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { vm.timerReset() }, enabled = left < total) {
                    Tx(l("Reset", "Azzera"), 15.sp, color = if (left < total) pal.muted else pal.outline)
                }
                TextButton(onClick = { vm.timerClose() }) { Tx(l("Close", "Chiudi"), 15.sp, FontWeight.SemiBold, pal.accent) }
            }
        }
    }
}
