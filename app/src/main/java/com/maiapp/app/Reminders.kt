package com.maiapp.app

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/**
 * Promemoria: se un'abitudine non e' stata completata, una notifica alle
 * 10:00 (mattina), 17:00 (pomeriggio), 21:00 (sera) e 00:00 (notte).
 * Per la notte, a mezzanotte si controlla il giorno appena finito.
 */
object Reminders {
    const val CHANNEL = "reminders"
    private val HOURS = intArrayOf(10, 17, 21, 0)

    fun isItalian(ctx: Context): Boolean {
        val sp = ctx.getSharedPreferences("mai_app", Context.MODE_PRIVATE)
        return when (sp.getInt("lang", 0)) {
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

    private fun pending(ctx: Context, slot: Int): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).putExtra("slot", slot)
        return PendingIntent.getBroadcast(
            ctx, 100 + slot, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextTime(slot: Int): Long {
        val now = LocalDateTime.now()
        var t = LocalDate.now().atTime(HOURS[slot], 0)
        if (!t.isAfter(now)) t = t.plusDays(1)
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun schedule(ctx: Context, slot: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTime(slot), pending(ctx, slot))
    }

    fun scheduleAll(ctx: Context) {
        for (s in 0..3) schedule(ctx, s)
    }

    fun cancelAll(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        for (s in 0..3) am.cancel(pending(ctx, s))
    }

    @SuppressLint("MissingPermission")
    fun notifyMissing(ctx: Context, slot: Int) {
        val sp = ctx.getSharedPreferences("mai_app", Context.MODE_PRIVATE)
        val today = LocalDate.now().toEpochDay()
        val day = if (slot == 3) today - 1 else today
        val missing = loadHabits(sp).filter { it.slot == slot && it.applies(day) && !it.isDone(day) }
        if (missing.isEmpty()) return
        val nm = NotificationManagerCompat.from(ctx)
        if (!nm.areNotificationsEnabled()) return

        val ita = isItalian(ctx)
        val names = missing.joinToString(", ") { it.name }
        val text = if (missing.size == 1) {
            (if (ita) "Non hai ancora completato: " else "You haven't completed yet: ") + names
        } else {
            (if (ita) "Ti restano da completare: " else "Still to complete: ") + names
        }
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Mai App")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            createChannel(ctx)
            nm.notify(200 + slot, n)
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
            Reminders.scheduleAll(ctx)
            return
        }
        val slot = intent.getIntExtra("slot", -1)
        if (slot !in 0..3) return
        Reminders.schedule(ctx, slot) // riprogramma quello di domani
        Reminders.notifyMissing(ctx, slot)
    }
}
