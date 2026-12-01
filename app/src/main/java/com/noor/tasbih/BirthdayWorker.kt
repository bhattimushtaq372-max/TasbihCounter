package com.noor.tasbih

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.Calendar

class BirthdayWorker(context: Context, parameters: WorkerParameters) : Worker(context, parameters) {
    @SuppressLint("MissingPermission")
    override fun doWork(): Result {
        val ctx = applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()
        if (Build.VERSION.SDK_INT >= 26) {
            (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(NotificationChannel("bday", ctx.getString(R.string.notification_channel), NotificationManager.IMPORTANCE_DEFAULT))
        }
        val now = Calendar.getInstance()
        val tom = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        Store.bdays(ctx).forEach { b ->
            val msg = when {
                b.month == now.get(Calendar.MONTH) + 1 && b.day == now.get(Calendar.DAY_OF_MONTH) ->
                    ctx.getString(R.string.birthday_notification_today, b.name)
                b.month == tom.get(Calendar.MONTH) + 1 && b.day == tom.get(Calendar.DAY_OF_MONTH) ->
                    ctx.getString(R.string.birthday_notification_tomorrow, b.name)
                else -> null
            }
            if (msg != null) {
                val n = NotificationCompat.Builder(ctx, "bday")
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(ctx.getString(R.string.notification_app_title)).setContentText(msg).setAutoCancel(true).build()
                NotificationManagerCompat.from(ctx).notify(b.id.toInt(), n)
            }
        }
        return Result.success()
    }
}
