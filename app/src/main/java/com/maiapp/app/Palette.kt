package com.maiapp.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Colore principale: versione per tema chiaro e per tema scuro. */
data class AccentPreset(val light: Color, val dark: Color)

/** Tonalita' di sfondo: sfondo, scheda, superficie dei campi, traccia (barre/anelli). */
data class BgPreset(val en: String, val ita: String, val bg: Color, val card: Color, val surface: Color, val track: Color)

/** Indice 6 = colore personalizzato (cursori RGB). */
const val ACCENT_CUSTOM = 6

val AccentPresets = listOf(
    AccentPreset(Color(0xFF0E8F83), Color(0xFF2DD4BF)), // verde acqua (predefinito)
    AccentPreset(Color(0xFF2563EB), Color(0xFF60A5FA)), // blu
    AccentPreset(Color(0xFF7C3AED), Color(0xFFA78BFA)), // viola
    AccentPreset(Color(0xFFDB2777), Color(0xFFF472B6)), // rosa
    AccentPreset(Color(0xFFEA580C), Color(0xFFFB923C)), // arancio
    AccentPreset(Color(0xFF334155), Color(0xFFCBD5E1))  // grafite
)

val LightBgs = listOf(
    BgPreset("Cream", "Crema", Color(0xFFF8F4EC), Color(0xFFFFFFFF), Color(0xFFF0EBE0), Color(0xFFE8E3D8)),
    BgPreset("White", "Bianco", Color(0xFFFFFFFF), Color(0xFFF2F5FA), Color(0xFFE6ECF5), Color(0xFFDCE3EE)),
    BgPreset("Grey", "Grigio", Color(0xFFEEF0F4), Color(0xFFFFFFFF), Color(0xFFE4E7ED), Color(0xFFDADEE6)),
    BgPreset("Mint", "Menta", Color(0xFFEDF6F3), Color(0xFFFFFFFF), Color(0xFFE0EEE9), Color(0xFFD3E5DE)),
    BgPreset("Rose", "Rosa", Color(0xFFFBF1EF), Color(0xFFFFFFFF), Color(0xFFF4E5E2), Color(0xFFEDD8D4))
)

val DarkBgs = listOf(
    BgPreset("Midnight", "Blu notte", Color(0xFF0B1220), Color(0xFF151F33), Color(0xFF1C2940), Color(0xFF223049)),
    BgPreset("Graphite", "Grafite", Color(0xFF15171B), Color(0xFF1F2228), Color(0xFF292D35), Color(0xFF333842)),
    BgPreset("Black", "Nero", Color(0xFF000000), Color(0xFF111214), Color(0xFF1B1D20), Color(0xFF26282C))
)

/** Testo scuro o bianco sopra il colore principale, in base alla luminosita'. */
fun onAccentFor(c: Color): Color = if (c.luminance() > 0.5f) Color(0xFF0B1220) else Color.White

fun buildPalette(dark: Boolean, accentId: Int, custom: Int, bgId: Int): Palette {
    val base = if (dark) DarkPalette else LightPalette
    val accent = if (accentId in AccentPresets.indices) {
        val p = AccentPresets[accentId]
        if (dark) p.dark else p.light
    } else {
        Color(custom)
    }
    val bgs = if (dark) DarkBgs else LightBgs
    val b = bgs[bgId.coerceIn(0, bgs.size - 1)]
    return base.copy(
        bg = b.bg, card = b.card, surface = b.surface, track = b.track,
        accent = accent, onAccent = onAccentFor(accent)
    )
}

@Composable
private fun ChannelSlider(label: String, value: Int, color: Color, onChange: (Int) -> Unit) {
    val pal = LocalPal.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Tx(label, 14.sp, FontWeight.SemiBold, pal.muted, Modifier.width(20.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color, inactiveTrackColor = pal.track)
        )
        Tx(value.toString(), 13.sp, color = pal.muted, modifier = Modifier.width(34.dp))
    }
}

@Composable
fun PaletteCard(vm: MainVM) {
    val pal = LocalPal.current
    val dark = vm.dark
    val custom = Color(vm.customAccent)
    val bgs = if (dark) DarkBgs else LightBgs
    val bgIdx = (if (dark) vm.bgDark else vm.bgLight).coerceIn(0, bgs.size - 1)

    SurfaceCard(Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(Ic.Palette, pal.muted, 22.dp)
                Spacer(Modifier.width(12.dp))
                Tx(l("Colour palette", "Palette colori"), 16.sp, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.resetPalette() }) { Tx(l("Reset", "Ripristina"), 14.sp, color = pal.accent) }
            }

            SectionLabel(l("Main colour", "Colore principale"))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in AccentPresets.indices) {
                    val c = if (dark) AccentPresets[i].dark else AccentPresets[i].light
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(c).clickable { vm.updateAccent(i) },
                        contentAlignment = Alignment.Center
                    ) { if (vm.accentId == i) AppIcon(Ic.Check, onAccentFor(c), 18.dp, 2.6f) }
                }
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(custom)
                        .border(1.5.dp, pal.outline, CircleShape)
                        .clickable { vm.updateAccent(ACCENT_CUSTOM) },
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon(if (vm.accentId == ACCENT_CUSTOM) Ic.Check else Ic.Pencil, onAccentFor(custom), 18.dp, 2.4f)
                }
            }

            if (vm.accentId == ACCENT_CUSTOM) {
                Spacer(Modifier.height(8.dp))
                val r = (custom.red * 255f).roundToInt()
                val g = (custom.green * 255f).roundToInt()
                val b = (custom.blue * 255f).roundToInt()
                ChannelSlider("R", r, Color(0xFFE53935)) { vm.updateCustom(Color(it, g, b).toArgb()) }
                ChannelSlider("G", g, Color(0xFF43A047)) { vm.updateCustom(Color(r, it, b).toArgb()) }
                ChannelSlider("B", b, Color(0xFF1E88E5)) { vm.updateCustom(Color(r, g, it).toArgb()) }
                Tx("#%02X%02X%02X".format(r, g, b), 13.sp, color = pal.muted)
            }

            SectionLabel(l("Background", "Sfondo") + " (" + (if (dark) l("dark theme", "tema scuro") else l("light theme", "tema chiaro")) + ")")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in bgs.indices) {
                    val shape = RoundedCornerShape(14.dp)
                    val sel = i == bgIdx
                    Box(
                        Modifier.size(52.dp).clip(shape).background(bgs[i].bg)
                            .border(if (sel) 2.5.dp else 1.dp, if (sel) pal.accent else pal.outline, shape)
                            .clickable { vm.updateBg(i) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(bgs[i].card))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Tx(if (LocalItalian.current) bgs[bgIdx].ita else bgs[bgIdx].en, 12.sp, color = pal.muted)
        }
    }
}
