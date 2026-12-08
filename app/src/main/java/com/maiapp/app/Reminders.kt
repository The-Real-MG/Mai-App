package com.maiapp.app

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/**
 * Promemoria "a calendario":
 *  - un avviso all'ora di INIZIO di ogni abitudine (se oggi e' un giorno attivo e non e' gia' completata);
 *  - se non e' stata completata, un secondo avviso X minuti prima della FINE,
 *    dove X sono i minuti richiesti per completarla;
 *  - per le abitudini "Mai": un messaggio di incoraggiamento all'ora indicata, se non si e' ceduto.
 * Si programma un allarme per ogni orario diverso usato dalle abitudini.
 */
object Reminders {
    const val CHANNEL = "reminders"

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences("mai_app", Context.MODE_PRIVATE)

    fun isItalian(ctx: Context): Boolean {
        return when (prefs(ctx).getInt("lang", 0)) {
            1 -> true
            2 -> false
            else -> Locale.getDefault().language == "it"
        }
    }

    fun createChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val name = if (isItalian(ctx)) "Promemoria abitudini" else "Habit reminders"
        nm.createNotificationChannel(NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun pending(ctx: Context, minutes: Int): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).putExtra("min", minutes)
        return PendingIntent.getBroadcast(
            ctx, 1000 + minutes, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextTime(minutes: Int): Long {
        val now = LocalDateTime.now()
        var t = LocalDate.now().atTime(minutes / 60, minutes % 60)
        if (!t.isAfter(now)) t = t.plusDays(1)
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    /** Annulla gli allarmi vecchi e programma quelli per gli orari usati dalle abitudini attuali. */
    fun rescheduleAll(ctx: Context) {
        val sp = prefs(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val old = sp.getString("sched", "") ?: ""
        for (p in old.split(",")) {
            val m = p.toIntOrNull()
            if (m != null) am.cancel(pending(ctx, m))
        }
        if (!sp.getBoolean("notif", true)) {
            sp.edit().putString("sched", "").apply()
            return
        }
        val times = sortedSetOf<Int>()
        for (h in loadHabits(sp)) {
            times.add(h.startMin)
            val last = h.lastCallMinutes()
            if (last != null) times.add(last)
        }
        for (m in times) {
            if (m in 0..1439) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTime(m), pending(ctx, m))
        }
        sp.edit().putString("sched", times.joinToString(",")).apply()
    }

    fun cancelAll(ctx: Context) {
        val sp = prefs(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        for (p in (sp.getString("sched", "") ?: "").split(",")) {
            val m = p.toIntOrNull()
            if (m != null) am.cancel(pending(ctx, m))
        }
        sp.edit().putString("sched", "").apply()
    }

    @SuppressLint("MissingPermission")
    fun notifyMissing(ctx: Context, minutes: Int) {
        val sp = prefs(ctx)
        val today = LocalDate.now().toEpochDay()
        val active = loadHabits(sp).filter { it.applies(today) }
        // Inizio: ora di cominciare (solo se non e' gia' fatta)
        val starting = active.filter { !it.avoid && it.startMin == minutes && !it.isDone(today) }
        // Ultimo avviso: X minuti prima della fine, se ancora da completare
        val lastCall = active.filter { !it.avoid && it.lastCallMinutes() == minutes && !it.isDone(today) }
        // "Mai": messaggio generale di incoraggiamento, solo se non si e' ceduto
        val keeping = active.filter { it.avoid && it.startMin == minutes && it.isDone(today) }
        if (starting.isEmpty() && lastCall.isEmpty() && keeping.isEmpty()) return
        val nm = NotificationManagerCompat.from(ctx)
        if (!nm.areNotificationsEnabled()) return

        val ita = isItalian(ctx)
        val lines = ArrayList<String>()
        if (starting.isNotEmpty()) {
            val names = starting.joinToString(", ") { it.name }
            lines.add((if (ita) "È ora di: " else "Time for: ") + names)
        }
        if (lastCall.isNotEmpty()) {
            if (lastCall.size == 1) {
                val h = lastCall[0]
                lines.add(
                    if (ita) "Ultima occasione: «${h.name}» finisce alle ${fmtHM(h.endMin)}" +
                        (if (h.minutes > 0) " (servono ${h.minutes} min)." else ".")
                    else "Last chance: \"${h.name}\" ends at ${fmtHM(h.endMin)}" +
                        (if (h.minutes > 0) " (${h.minutes} min needed)." else ".")
                )
            } else {
                val names = lastCall.joinToString(", ") { it.name }
                lines.add((if (ita) "Ultima occasione per: " else "Last chance for: ") + names)
            }
        }
        if (keeping.isNotEmpty()) {
            val names = keeping.joinToString(", ") { it.name }
            lines.add((if (ita) "Continua così! Oggi stai evitando: " else "Keep it up! Today you're avoiding: ") + names)
        }
        val text = lines.joinToString("\n")

        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Mai App")
            .setContentText(lines[0])
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            createChannel(ctx)
            nm.notify(2000 + minutes, n)
        } catch (e: SecurityException) {
            // permesso notifiche negato: niente da fare
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val sp = ctx.getSharedPreferences("mai_app", Context.MODE_PRIVATE)
        if (!sp.getBoolean("notif", true)) return
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            Reminders.rescheduleAll(ctx)
            return
        }
        val min = intent.getIntExtra("min", -1)
        if (min !in 0..1439) return
        Reminders.rescheduleAll(ctx) // riprogramma anche quello di domani
        Reminders.notifyMissing(ctx, min)
    }
}
