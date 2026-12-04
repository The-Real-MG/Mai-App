package com.maiapp.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Sviluppatore mostrato nell'intro e nei crediti: cambialo qui. */
const val DEV_NAME = "TheRealMG"

data class Palette(
    val dark: Boolean,
    val bg: Color,
    val card: Color,
    val surface: Color,
    val text: Color,
    val muted: Color,
    val track: Color,
    val outline: Color,
    val accent: Color,
    val onAccent: Color,
    val positive: Color,
    val negative: Color,
    val warn: Color
)

val LightPalette = Palette(
    dark = false,
    bg = Color(0xFFF8F4EC),
    card = Color(0xFFFFFFFF),
    surface = Color(0xFFF0EBE0),
    text = Color(0xFF0F172A),
    muted = Color(0xFF64748B),
    track = Color(0xFFE8E3D8),
    outline = Color(0xFFCBD5E1),
    accent = Color(0xFF0E8F83),
    onAccent = Color(0xFFFFFFFF),
    positive = Color(0xFF15803D),
    negative = Color(0xFFDC2626),
    warn = Color(0xFFE8B930)
)

val DarkPalette = Palette(
    dark = true,
    bg = Color(0xFF0B1220),
    card = Color(0xFF151F33),
    surface = Color(0xFF1C2940),
    text = Color(0xFFE8EDF7),
    muted = Color(0xFF94A3B8),
    track = Color(0xFF223049),
    outline = Color(0xFF3B4A63),
    accent = Color(0xFF2DD4BF),
    onAccent = Color(0xFF04201C),
    positive = Color(0xFF4ADE80),
    negative = Color(0xFFF87171),
    warn = Color(0xFFFACC15)
)

/** Colori delle abitudini (blu, arancio, giallo, azzurro, viola, rosso, verde acqua, verde). */
val HabitColors = listOf(
    Color(0xFF3B82C4),
    Color(0xFFF08A3C),
    Color(0xFFE8B930),
    Color(0xFF22C7DB),
    Color(0xFF9355C9),
    Color(0xFFEF5B4B),
    Color(0xFF0E8F83),
    Color(0xFF4CAF50)
)

val LocalPal = staticCompositionLocalOf { LightPalette }
val LocalItalian = staticCompositionLocalOf { true }

/** Testo a due lingue: l("English", "Italiano"). */
@Composable
fun l(en: String, ita: String): String = if (LocalItalian.current) ita else en

val DAYS_IT = listOf("Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom")
val DAYS_EN = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
val DAYS_FULL_IT = listOf("Lunedì", "Martedì", "Mercoledì", "Giovedì", "Venerdì", "Sabato", "Domenica")
val DAYS_FULL_EN = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
val MONTHS_IT = listOf(
    "Gennaio", "Febbraio", "Marzo", "Aprile", "Maggio", "Giugno",
    "Luglio", "Agosto", "Settembre", "Ottobre", "Novembre", "Dicembre"
)
val MONTHS_EN = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

@Composable
fun dayShort(i: Int): String = if (LocalItalian.current) DAYS_IT[i] else DAYS_EN[i]

@Composable
fun slotName(i: Int): String = when (i) {
    0 -> l("Morning", "Mattina")
    1 -> l("Afternoon", "Pomeriggio")
    2 -> l("Evening", "Sera")
    3 -> l("Night", "Notte")
    else -> l("All day", "Tutto il giorno")
}

@Composable
fun MaiTheme(pal: Palette, italian: Boolean, content: @Composable () -> Unit) {
    val dark = pal.dark
    val scheme = if (dark) {
        darkColorScheme(primary = pal.accent, onPrimary = pal.onAccent, background = pal.bg, surface = pal.card, onSurface = pal.text)
    } else {
        lightColorScheme(primary = pal.accent, onPrimary = pal.onAccent, background = pal.bg, surface = pal.card, onSurface = pal.text)
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalPal provides pal,
            LocalItalian provides italian,
            LocalContentColor provides pal.text
        ) {
            content()
        }
    }
}

/** Testo con i parametri tipografici della guida di stile. */
@Composable
fun Tx(
    s: String,
    size: TextUnit = 15.sp,
    weight: FontWeight = FontWeight.Normal,
    color: Color = LocalPal.current.text,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign? = null
) {
    Text(
        text = s,
        modifier = modifier,
        color = color,
        fontSize = size,
        fontWeight = weight,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = align
    )
}

/** Scheda bianca arrotondata (22 dp) con ombra leggerissima, come nella foto. */
@Composable
fun SurfaceCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .shadow(
                if (pal.dark) 0.dp else 4.dp, shape, clip = false,
                ambientColor = Color.Black.copy(alpha = 0.10f),
                spotColor = Color.Black.copy(alpha = 0.10f)
            )
            .background(pal.card, shape)
            .padding(16.dp)
    ) {
        content()
    }
}

/** Chip a pillola: selezionato = pieno, non selezionato = superficie con bordo. */
@Composable
fun Chip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    color: Color = LocalPal.current.accent,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val pal = LocalPal.current
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .background(if (selected) color else pal.surface, shape)
            .border(1.dp, if (selected) color else pal.outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 2.dp else 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Tx(
            label, if (compact) 13.sp else 14.sp,
            if (selected) FontWeight.SemiBold else FontWeight.Normal,
            if (selected) (if (color == pal.accent) pal.onAccent else Color.White) else pal.text,
            maxLines = 1
        )
    }
}

@Composable
fun SectionLabel(s: String) {
    Tx(s, 13.sp, FontWeight.SemiBold, LocalPal.current.muted, Modifier.padding(top = 18.dp, bottom = 8.dp))
}

@Composable
fun ScreenTitle(s: String) {
    Column(Modifier.padding(bottom = 14.dp), verticalArrangement = Arrangement.Center) {
        Tx(s, 28.sp, FontWeight.Bold)
    }
}

@Composable
fun AppSwitch(checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val pal = LocalPal.current
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = pal.onAccent,
            checkedTrackColor = pal.accent,
            checkedBorderColor = pal.accent,
            uncheckedThumbColor = pal.muted,
            uncheckedTrackColor = pal.track,
            uncheckedBorderColor = pal.outline,
            disabledCheckedTrackColor = pal.track,
            disabledUncheckedTrackColor = pal.track,
            disabledUncheckedBorderColor = pal.outline,
            disabledCheckedThumbColor = pal.muted,
            disabledUncheckedThumbColor = pal.outline,
            disabledCheckedBorderColor = pal.outline
        )
    )
}
