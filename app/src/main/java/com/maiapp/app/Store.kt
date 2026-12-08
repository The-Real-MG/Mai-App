package com.maiapp.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId

/** Negozio: i gettoni premio guadagnati con le abitudini si spendono nei premi inseriti a mano. */
@Composable
fun StoreScreen(vm: MainVM) {
    val pal = LocalPal.current
    var name by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var editId by remember { mutableLongStateOf(-1L) }
    var toBuy by remember { mutableStateOf<Reward?>(null) }
    var toDelete by remember { mutableStateOf<Reward?>(null) }
    val costInt = cost.toIntOrNull() ?: 0
    val canSave = name.isNotBlank() && costInt > 0

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(top = 16.dp, bottom = 40.dp)
    ) {
        ScreenTitle(l("Store", "Negozio"))

        // Saldo
        SurfaceCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(60.dp).clip(CircleShape).background(pal.accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) { AppIcon(Ic.Coin, pal.accent, 34.dp) }
                Spacer(Modifier.width(16.dp))
                Column {
                    Tx(vm.tokens.toString(), 36.sp, FontWeight.Bold, pal.accent)
                    Tx(
                        if (vm.tokens == 1) l("reward token", "gettone premio") else l("reward tokens", "gettoni premio"),
                        14.sp, color = pal.muted
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Tx(
            l("You earn tokens by completing your habits. Spend them on the rewards you add below.",
                "Guadagni gettoni completando le abitudini. Spendili nei premi che aggiungi qui sotto."),
            13.sp, color = pal.muted
        )

        // Nuovo premio / modifica
        SectionLabel(if (editId >= 0) l("Edit reward", "Modifica premio") else l("New reward", "Nuovo premio"))
        SurfaceCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    label = { Tx(l("Reward name", "Nome del premio"), 14.sp, color = pal.muted) },
                    colors = appFieldColors()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = cost,
                    onValueChange = { s -> cost = s.filter { c -> c.isDigit() }.take(4) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Tx(l("Value (tokens)", "Valore (gettoni)"), 14.sp, color = pal.muted) },
                    colors = appFieldColors()
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        vm.saveReward(editId, name, costInt)
                        name = ""
                        cost = ""
                        editId = -1L
                    },
                    enabled = canSave,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = pal.accent, contentColor = pal.onAccent,
                        disabledContainerColor = pal.track, disabledContentColor = pal.muted
                    )
                ) {
                    Tx(
                        if (editId >= 0) l("Save changes", "Salva modifiche") else l("Add reward", "Aggiungi premio"),
                        16.sp, FontWeight.SemiBold, if (canSave) pal.onAccent else pal.muted
                    )
                }
                if (editId >= 0) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            name = ""
                            cost = ""
                            editId = -1L
                        },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.5.dp, pal.outline)
                    ) { Tx(l("Discard", "Annulla"), 16.sp, FontWeight.SemiBold) }
                }
            }
        }

        // Elenco premi
        SectionLabel(l("Rewards", "Premi"))
        if (vm.rewards.isEmpty()) {
            Tx(
                l("No rewards yet. Add one above, for example \"Movie night\" worth 10.",
                    "Nessun premio. Aggiungine uno qui sopra, ad esempio «Serata film» da 10."),
                14.sp, color = pal.muted
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (r in vm.rewards.toList()) {
                    RewardRow(
                        r, vm.tokens,
                        onBuy = { toBuy = r },
                        onEdit = {
                            name = r.name
                            cost = r.cost.toString()
                            editId = r.id
                        },
                        onDelete = { toDelete = r }
                    )
                }
            }
        }

        // Ultimi acquisti
        if (vm.purchases.isNotEmpty()) {
            SectionLabel(l("Recent purchases", "Acquisti recenti"))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (p in vm.purchases.take(10)) {
                    val d = Instant.ofEpochMilli(p.at).atZone(ZoneId.systemDefault()).toLocalDate()
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Tx("${d.dayOfMonth}/${d.monthValue}", 13.sp, color = pal.muted, modifier = Modifier.width(44.dp))
                        Tx(p.name, 15.sp, modifier = Modifier.weight(1f), maxLines = 1)
                        Tx("-${p.cost}", 15.sp, FontWeight.SemiBold, pal.negative)
                    }
                }
            }
        }
    }

    val buying = toBuy
    if (buying != null) {
        AlertDialog(
            onDismissRequest = { toBuy = null },
            containerColor = pal.card,
            title = { Tx(l("Buy this reward?", "Comprare questo premio?"), 18.sp, FontWeight.Bold) },
            text = {
                Tx(
                    l("\"${buying.name}\" costs ${buying.cost} tokens. You'll have ${vm.tokens - buying.cost} left.",
                        "«${buying.name}» costa ${buying.cost} gettoni. Te ne resteranno ${vm.tokens - buying.cost}."),
                    15.sp, color = pal.muted
                )
            },
            confirmButton = {
                TextButton(onClick = { vm.buy(buying); toBuy = null }) {
                    Tx(l("Buy", "Compra"), 15.sp, FontWeight.SemiBold, pal.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { toBuy = null }) { Tx(l("Cancel", "Annulla"), 15.sp, color = pal.muted) }
            }
        )
    }

    val deleting = toDelete
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = pal.card,
            title = { Tx(l("Delete this reward?", "Eliminare questo premio?"), 18.sp, FontWeight.Bold) },
            text = { Tx("«${deleting.name}»", 15.sp, color = pal.muted) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteReward(deleting.id)
                    if (editId == deleting.id) {
                        name = ""
                        cost = ""
                        editId = -1L
                    }
                    toDelete = null
                }) { Tx(l("Delete", "Elimina"), 15.sp, FontWeight.SemiBold, pal.negative) }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Tx(l("Cancel", "Annulla"), 15.sp, color = pal.muted) }
            }
        )
    }
}

@Composable
private fun RewardRow(r: Reward, tokens: Int, onBuy: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val pal = LocalPal.current
    val can = tokens >= r.cost
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(pal.card, shape).padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Tx(r.name, 16.sp, FontWeight.SemiBold, maxLines = 2)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(Ic.Coin, pal.accent, 14.dp)
                Spacer(Modifier.width(4.dp))
                Tx(r.cost.toString(), 13.sp, color = pal.muted)
            }
        }
        Box(Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onEdit), contentAlignment = Alignment.Center) {
            AppIcon(Ic.Pencil, pal.muted, 18.dp)
        }
        Box(Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onDelete), contentAlignment = Alignment.Center) {
            AppIcon(Ic.Trash, pal.muted, 18.dp)
        }
        Spacer(Modifier.width(4.dp))
        Button(
            onClick = onBuy,
            enabled = can,
            modifier = Modifier.height(40.dp),
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = pal.accent, contentColor = pal.onAccent,
                disabledContainerColor = pal.track, disabledContentColor = pal.muted
            )
        ) { Tx(l("Buy", "Compra"), 14.sp, FontWeight.SemiBold, if (can) pal.onAccent else pal.muted) }
    }
}
