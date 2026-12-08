package com.maiapp.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

enum class Ic {
    Home, Chart, Plus, People, Settings, Check, Close, Back, Next, Trash, Pencil, Globe, Moon, Info, Lock, Timer, Bell, Palette, Shield, Coin, Store,
    Meditate, Run, Book, Glass, Notebook, Heart, Dumbbell, Leaf, Music, Star, Coffee
}

/** Icone offerte per le abitudini (in quest'ordine: l'indice viene salvato). */
val HabitIcons = listOf(
    Ic.Meditate, Ic.Run, Ic.Book, Ic.Glass, Ic.Notebook, Ic.Heart,
    Ic.Moon, Ic.Dumbbell, Ic.Leaf, Ic.Music, Ic.Star, Ic.Coffee
)

/** Icone a linea disegnate a mano su una griglia 24x24, punte e giunzioni arrotondate. */
@Composable
fun AppIcon(ic: Ic, tint: Color, dia: Dp = 24.dp, sw: Float = 2f) {
    Canvas(Modifier.size(dia)) {
        val k = this.size.width / 24f
        scale(k, Offset.Zero) {
            val st = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun poly(vararg v: Float) {
                val p = Path()
                var i = 0
                while (i + 1 < v.size) {
                    if (i == 0) p.moveTo(v[i], v[i + 1]) else p.lineTo(v[i], v[i + 1])
                    i += 2
                }
                drawPath(p, tint, style = st)
            }
            fun line(a: Float, b: Float, c: Float, d: Float) = poly(a, b, c, d)
            fun circ(x: Float, y: Float, r: Float) = drawCircle(tint, r, Offset(x, y), style = st)
            fun rr(x: Float, y: Float, w: Float, h: Float, r: Float) =
                drawRoundRect(tint, Offset(x, y), Size(w, h), CornerRadius(r, r), style = st)
            fun path(b: Path.() -> Unit) = drawPath(Path().apply(b), tint, style = st)

            when (ic) {
                Ic.Home -> {
                    poly(3f, 11f, 12f, 3f, 21f, 11f)
                    poly(5f, 9.5f, 5f, 20f, 19f, 20f, 19f, 9.5f)
                    poly(10f, 20f, 10f, 14f, 14f, 14f, 14f, 20f)
                }
                Ic.Chart -> {
                    poly(3f, 3f, 3f, 21f, 21f, 21f)
                    poly(7f, 16f, 11f, 11f, 14f, 14f, 20f, 7f)
                    poly(15f, 7f, 20f, 7f, 20f, 12f)
                }
                Ic.Plus -> {
                    line(12f, 5f, 12f, 19f)
                    line(5f, 12f, 19f, 12f)
                }
                Ic.People -> {
                    circ(9f, 8f, 3.2f)
                    poly(3f, 20f, 3.5f, 17f, 6f, 15f, 12f, 15f, 14.5f, 17f, 15f, 20f)
                    circ(17.5f, 9f, 2.5f)
                    poly(17f, 14.5f, 20f, 15.5f, 21.5f, 19f)
                }
                Ic.Settings -> {
                    circ(12f, 12f, 3f)
                    circ(12f, 12f, 6.5f)
                    for (i in 0 until 8) {
                        val a = Math.toRadians(i * 45.0)
                        val c = cos(a).toFloat()
                        val s = sin(a).toFloat()
                        line(12f + 6.5f * c, 12f + 6.5f * s, 12f + 9.5f * c, 12f + 9.5f * s)
                    }
                }
                Ic.Check -> poly(5f, 12.5f, 10f, 17.5f, 19f, 7f)
                Ic.Close -> {
                    line(6f, 6f, 18f, 18f)
                    line(18f, 6f, 6f, 18f)
                }
                Ic.Back -> poly(15f, 5f, 8f, 12f, 15f, 19f)
                Ic.Next -> poly(9f, 5f, 16f, 12f, 9f, 19f)
                Ic.Trash -> {
                    line(4f, 7f, 20f, 7f)
                    poly(9f, 7f, 9f, 4f, 15f, 4f, 15f, 7f)
                    poly(6f, 7f, 7f, 20f, 17f, 20f, 18f, 7f)
                    line(10f, 11f, 10f, 16f)
                    line(14f, 11f, 14f, 16f)
                }
                Ic.Pencil -> {
                    poly(4f, 20f, 5f, 15f, 16f, 4f, 20f, 8f, 9f, 19f, 4f, 20f)
                    line(14f, 6f, 18f, 10f)
                }
                Ic.Globe -> {
                    circ(12f, 12f, 9f)
                    line(3f, 12f, 21f, 12f)
                    drawOval(tint, Offset(7f, 3f), Size(10f, 18f), style = st)
                }
                Ic.Moon -> path {
                    moveTo(15f, 4f)
                    cubicTo(8f, 5f, 5f, 11f, 8f, 16f)
                    cubicTo(11f, 20.5f, 17f, 20f, 20f, 15.5f)
                    cubicTo(14f, 16f, 12f, 9f, 15f, 4f)
                }
                Ic.Info -> {
                    circ(12f, 12f, 9f)
                    line(12f, 11f, 12f, 17f)
                    line(12f, 7.5f, 12f, 7.6f)
                }
                Ic.Lock -> {
                    rr(5f, 11f, 14f, 10f, 2.5f)
                    poly(8f, 11f, 8f, 8f, 10f, 5.5f, 14f, 5.5f, 16f, 8f, 16f, 11f)
                }
                Ic.Timer -> {
                    circ(12f, 13.5f, 8f)
                    line(12f, 13.5f, 12f, 9f)
                    line(10f, 2.5f, 14f, 2.5f)
                    line(12f, 2.5f, 12f, 5.5f)
                }
                Ic.Bell -> {
                    poly(5f, 17f, 7f, 15f, 7f, 10f, 8.5f, 7f, 12f, 5.5f, 15.5f, 7f, 17f, 10f, 17f, 15f, 19f, 17f, 5f, 17f)
                    line(10f, 20f, 14f, 20f)
                    line(12f, 3f, 12f, 5.5f)
                }
                Ic.Coin -> {
                    circ(12f, 12f, 9f)
                    circ(12f, 12f, 5.5f)
                }
                Ic.Store -> {
                    rr(4f, 8f, 16f, 13f, 3f)
                    path {
                        moveTo(9f, 8f)
                        lineTo(9f, 7f)
                        cubicTo(9f, 5.2f, 10.3f, 4f, 12f, 4f)
                        cubicTo(13.7f, 4f, 15f, 5.2f, 15f, 7f)
                        lineTo(15f, 8f)
                    }
                }
                Ic.Shield -> {
                    path {
                        moveTo(12f, 3f)
                        lineTo(19f, 6f)
                        lineTo(19f, 12f)
                        cubicTo(19f, 16.5f, 16f, 19.5f, 12f, 21f)
                        cubicTo(8f, 19.5f, 5f, 16.5f, 5f, 12f)
                        lineTo(5f, 6f)
                        close()
                    }
                    poly(9f, 12f, 11f, 14f, 15f, 10f)
                }
                Ic.Palette -> {
                    circ(12f, 12f, 9f)
                    circ(8f, 10f, 1f)
                    circ(12f, 7f, 1f)
                    circ(16f, 10f, 1f)
                    circ(9f, 15f, 1f)
                }
                Ic.Meditate -> {
                    circ(12f, 5.5f, 2.2f)
                    poly(12f, 9f, 12f, 14f)
                    poly(6f, 12f, 9f, 10.5f, 15f, 10.5f, 18f, 12f)
                    poly(3.5f, 19f, 8f, 19f, 12f, 15f, 16f, 19f, 20.5f, 19f)
                }
                Ic.Run -> {
                    circ(14f, 4.5f, 2f)
                    poly(13f, 8f, 10f, 12f, 13f, 15f, 11f, 20f)
                    poly(10f, 12f, 6f, 12f, 5f, 10f)
                    poly(13f, 8f, 17f, 10f, 19f, 9f)
                    poly(13f, 15f, 16f, 18f, 19f, 18f)
                }
                Ic.Book -> {
                    line(12f, 6f, 12f, 20f)
                    poly(12f, 6f, 7f, 4f, 3f, 5f, 3f, 18f, 7f, 17f, 12f, 20f, 17f, 17f, 21f, 18f, 21f, 5f, 17f, 4f, 12f, 6f)
                }
                Ic.Glass -> {
                    poly(6f, 3f, 7.5f, 21f, 16.5f, 21f, 18f, 3f, 6f, 3f)
                    line(6.8f, 11f, 17.2f, 11f)
                }
                Ic.Notebook -> {
                    rr(5f, 3f, 14f, 18f, 2.5f)
                    line(9f, 8f, 15f, 8f)
                    line(9f, 12f, 15f, 12f)
                    line(9f, 16f, 12f, 16f)
                }
                Ic.Heart -> path {
                    moveTo(12f, 20f)
                    cubicTo(4f, 14f, 3f, 9f, 6f, 6.5f)
                    cubicTo(8.5f, 4.5f, 11f, 6f, 12f, 8f)
                    cubicTo(13f, 6f, 15.5f, 4.5f, 18f, 6.5f)
                    cubicTo(21f, 9f, 20f, 14f, 12f, 20f)
                }
                Ic.Dumbbell -> {
                    line(6f, 12f, 18f, 12f)
                    line(6f, 8f, 6f, 16f)
                    line(3f, 10f, 3f, 14f)
                    line(18f, 8f, 18f, 16f)
                    line(21f, 10f, 21f, 14f)
                }
                Ic.Leaf -> {
                    path {
                        moveTo(5f, 19f)
                        cubicTo(5f, 9f, 11f, 5f, 19f, 5f)
                        cubicTo(19f, 13f, 15f, 19f, 5f, 19f)
                    }
                    poly(5f, 19f, 13f, 11f)
                }
                Ic.Music -> {
                    poly(9f, 18f, 9f, 5f, 19f, 3f, 19f, 16f)
                    circ(7f, 18f, 2f)
                    circ(17f, 16f, 2f)
                }
                Ic.Star -> {
                    val pts = FloatArray(22)
                    for (i in 0..10) {
                        val a = Math.toRadians(-90.0 + i * 36.0)
                        val r = if (i % 2 == 0) 9.5f else 4.2f
                        pts[i * 2] = 12f + r * cos(a).toFloat()
                        pts[i * 2 + 1] = 12.5f + r * sin(a).toFloat()
                    }
                    poly(*pts)
                }
                Ic.Coffee -> {
                    poly(4f, 8f, 4f, 15f, 8f, 19f, 14f, 19f, 18f, 15f, 18f, 8f, 4f, 8f)
                    poly(18f, 10f, 21f, 10f, 21f, 13f, 18f, 13f)
                    line(8f, 3.5f, 8f, 5.5f)
                    line(12f, 3.5f, 12f, 5.5f)
                }
            }
        }
    }
}
