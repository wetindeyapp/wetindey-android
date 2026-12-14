/*
 * Wetin Dey — app-wide settings and helpers added on top of the Telegram Android source.
 * Licensed under GNU GPL v. 2 or later, like the rest of this project.
 */

package org.telegram.messenger;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;

import androidx.core.app.NotificationCompat;

import com.google.firebase.messaging.FirebaseMessaging;

import org.telegram.ui.LaunchActivity;

import java.util.Map;

public final class WetinDey {

    /** The Hub page shown in the Hub tab (hosted on your server, managed from /wetindeyapp/admin/). */
    public static final String HUB_URL = "https://wetindey.space/wetindeyapp/";
    /** Only pages on this host open inside the Hub tab; every other link leaves it. */
    public static final String HUB_HOST = "wetindey.space";
    public static final String HUB_PATH = "/wetindeyapp";
    /** Must match "Push topic" in the admin dashboard's Settings. */
    public static final String PUSH_TOPIC = "wetindey_all";

    private static final String CHANNEL_ID = "wd_hub";
    private static volatile boolean subscribed;

    private WetinDey() {
    }

    /** Subscribes this phone to the Hub announcement topic. Safe to call many times. */
    public static void subscribeToHubTopic() {
        if (subscribed) {
            return;
        }
        try {
            FirebaseMessaging.getInstance().subscribeToTopic(PUSH_TOPIC).addOnCompleteListener(task -> {
                subscribed = task.isSuccessful();
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.d("WetinDey: topic " + PUSH_TOPIC + " subscribed=" + subscribed);
                }
            });
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    /** True for pushes sent from the Wetin Dey admin dashboard (not Telegram's own pushes). */
    public static boolean isHubPush(Map<String, String> data) {
        return data != null && "hub".equals(data.get("wd_type"));
    }

    /**
     * Shows a dashboard notification while the app is open. When the app is in the background,
     * Android shows it by itself from the notification part of the message.
     */
    public static void showHubNotification(String title, String body, Map<String, String> data) {
        final Context context = ApplicationLoader.applicationContext;
        if (context == null || TextUtils.isEmpty(title)) {
            return;
        }
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Wetin Dey news", NotificationManager.IMPORTANCE_DEFAULT);
                channel.setDescription("Announcements from the Wetin Dey team");
                nm.createNotificationChannel(channel);
            }
            String link = data != null ? data.get("link") : null;
            Intent intent;
            if (!TextUtils.isEmpty(link) && (link.startsWith("https://") || link.startsWith("http://"))) {
                intent = new Intent(Intent.ACTION_VIEW, Uri.parse(link)); // t.me links come back into Wetin Dey
            } else {
                intent = new Intent(context, LaunchActivity.class);
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(context, (int) System.currentTimeMillis(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            NotificationCompat.Builder b = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.notification)
                .setColor(0xff3D8D19)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pi);
            nm.notify(CHANNEL_ID, (int) (System.currentTimeMillis() & 0x7fffffff), b.build());
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }
}
