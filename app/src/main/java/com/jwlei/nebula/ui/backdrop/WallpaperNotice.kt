package com.jwlei.nebula.ui.backdrop

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.jwlei.nebula.LauncherActivity
import com.jwlei.nebula.R

// Nebula: "New wallpaper", when blur is on and the picture Backdrop blurs
// is of the old one. Its tap brings the home screen back and takes the
// new picture there (BackdropCapture.now()), so the blink comes when the
// user asks for it. Gone again once a picture is taken. With the screen
// capture it comes after Android's own question has been up (PictureAge.step).
object WallpaperNotice {

    const val ACTION_CAPTURE = "com.jwlei.nebula.action.CAPTURE_WALLPAPER"
    private const val CHANNEL_ID = "wallpaper_blur"
    private const val NOTIFICATION_ID = 0x5C

    // The wallpaper last asked about: dismissed, the notice doesn't come
    // back for it on every return home.
    private var askedFor = BackdropStore.NO_ID

    // False where Nebula may not post (the permission, or notifications
    // switched off for it): the picture is then taken by itself.
    fun post(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
            ?.takeIf { it.areNotificationsEnabled() && channelOn(context, it) } ?: return false
        val wallpaper = BackdropStore.wallpaperId(context)
        if (wallpaper == BackdropStore.NO_ID || wallpaper != askedFor) notify(context, manager, wallpaper)
        return true
    }

    // The channel, made if it isn't yet; false when the user switched it off.
    private fun channelOn(context: Context, manager: NotificationManager): Boolean {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.wallpaper_notice_channel),
            NotificationManager.IMPORTANCE_LOW
        ).apply { setShowBadge(false) }
        manager.createNotificationChannel(channel)
        return manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    private fun notify(context: Context, manager: NotificationManager, wallpaper: Int) {
        val open = PendingIntent.getActivity(
            context,
            0,
            // Signed: the home screen takes this action from Nebula alone.
            com.jwlei.nebula.ui.OwnIntents.sign(
                context,
                Intent(context, LauncherActivity::class.java)
                    .setAction(ACTION_CAPTURE)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_wallpaper)
            .setContentTitle(context.getString(R.string.wallpaper_notice_title))
            .setContentText(context.getString(R.string.wallpaper_notice_text))
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
        askedFor = wallpaper
    }

    // What Android wants on show while the screen is captured, for the second
    // or two that takes (ScreenCaptureService).
    fun capturing(context: Context): Notification {
        context.getSystemService(NotificationManager::class.java)?.let { channelOn(context, it) }
        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_wallpaper)
            .setContentTitle(context.getString(R.string.backdrop_capture))
            .build()
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
    }
}
