package com.maiapp.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/** Pannello di conferma per le abitudini "Mai": registra, aggiunge o rimuove un cedimento. */
@Composable
fun SlipPanel(vm: MainVM) {
    val pal = LocalPal.current
    val h = vm.slipHabitObj()
    if (h == null) {
        LaunchedEffect(Unit) { vm.closeSlip() }
        return
    }
    val day = vm.slipDay
    val cnt = h.count(day)
    val isToday = day == vm.today()
    val whenText = if (isToday) l("today", "oggi") else l("on ", "il ") + dateText(day)
    val streakNow = h.streak(vm.today())

    Dialog(onDismissRequest = { vm.closeSlip() }) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(pal.card)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(pal.negative.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) { AppIcon(Ic.Shield, pal.negative, 32.dp) }
            Spacer(Modifier.height(14.dp))
            Tx(
                if (cnt == 0) l("Did you slip?", "Hai ceduto?") else l("Slips recorded: ", "Cedimenti registrati: ") + cnt,
                20.sp, FontWeight.Bold, align = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            if (cnt == 0) {
                Tx(
                    l("You're about to record that $whenText you gave in to \"${h.name}\".", "Stai per segnare che $whenText hai ceduto a «${h.name}».") +
                        if (isToday && streakNow > 0) {
                            l(" Your streak of $streakNow days will restart from zero.", " La tua serie di $streakNow giorni ripartirà da zero.")
                        } else {
                            ""
                        },
                    14.sp, color = pal.muted, align = TextAlign.Center
                )
            } else {
                Tx(
                    l("Slips recorded $whenText for \"${h.name}\". You can add another one or remove the last.",
                        "Cedimenti registrati $whenText per «${h.name}». Puoi aggiungerne un altro o rimuovere l'ultimo."),
                    14.sp, color = pal.muted, align = TextAlign.Center
                )
            }
            Spacer(Modifier.height(20.dp))

            Button(
                onClick = { vm.addSlip() },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal.negative, contentColor = Color.White)
            ) {
                Tx(
                    if (cnt == 0) l("Yes, I slipped", "Sì, ho ceduto") else l("I slipped again", "Ho ceduto di nuovo"),
                    16.sp, FontWeight.SemiBold, Color.White
                )
            }
            Spacer(Modifier.height(10.dp))
            if (cnt == 0) {
                OutlinedButton(
                    onClick = { vm.closeSlip() },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.5.dp, pal.outline)
                ) { Tx(l("Cancel", "Annulla"), 16.sp, FontWeight.SemiBold) }
            } else {
                OutlinedButton(
                    onClick = { vm.removeSlip() },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.5.dp, pal.outline)
                ) { Tx(l("Remove the last slip", "Rimuovi l'ultimo cedimento"), 16.sp, FontWeight.SemiBold) }
                TextButton(onClick = { vm.closeSlip() }) { Tx(l("Close", "Chiudi"), 15.sp, FontWeight.SemiBold, pal.accent) }
            }
        }
    }
}
