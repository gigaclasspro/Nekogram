package tw.nekomimi.nekogram.smartmonitor;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import org.telegram.messenger.R;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayDeque;
import java.util.Calendar;

public final class SmartMonitorNotifier {
    private static final String CHANNEL_CRITICAL = "smart_monitor_critical";
    private static final String CHANNEL_NORMAL = "smart_monitor_normal";
    private static final ArrayDeque<Long> lastNotificationTimes = new ArrayDeque<>();

    private SmartMonitorNotifier() {
    }

    public static void notifyEvent(Context context, SmartMonitorEvent event, SmartMonitorConfig config, SmartMonitorSource source) {
        if (context == null || event == null || event.severity == SmartMonitorSeverity.SILENT) {
            return;
        }
        boolean bypassQuietHours = source != null && source.bypassQuietHours;
        boolean bypassRateLimit = source != null && source.bypassRateLimit;
        if (!bypassQuietHours && config != null && config.quietHoursEnabled && isInQuietHours(config)) {
            return;
        }
        if (!bypassRateLimit && config != null && isRateLimited(config.maxNotificationsPerMinute)) {
            return;
        }

        ensureChannels(context);

        Intent intent = new Intent(context, LaunchActivity.class);
        intent.setAction("org.telegram.smartmonitor.OPEN");
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                Math.abs(event.eventId.hashCode()),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String channel = event.severity == SmartMonitorSeverity.CRITICAL ? CHANNEL_CRITICAL : CHANNEL_NORMAL;
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channel)
                .setContentTitle(event.title)
                .setContentText(event.snippet)
                .setSmallIcon(R.drawable.notification)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE);

        if (event.severity == SmartMonitorSeverity.CRITICAL) {
            builder.setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setDefaults(NotificationCompat.DEFAULT_ALL);
        } else {
            builder.setPriority(NotificationCompat.PRIORITY_DEFAULT);
        }

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(Math.abs(event.eventId.hashCode()), builder.build());
        }
    }

    private static void ensureChannels(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }

        NotificationChannel critical = manager.getNotificationChannel(CHANNEL_CRITICAL);
        if (critical == null) {
            critical = new NotificationChannel(CHANNEL_CRITICAL, "Smart Monitor Critical", NotificationManager.IMPORTANCE_HIGH);
            critical.enableVibration(true);
            manager.createNotificationChannel(critical);
        }

        NotificationChannel normal = manager.getNotificationChannel(CHANNEL_NORMAL);
        if (normal == null) {
            normal = new NotificationChannel(CHANNEL_NORMAL, "Smart Monitor", NotificationManager.IMPORTANCE_DEFAULT);
            normal.enableVibration(false);
            manager.createNotificationChannel(normal);
        }
    }

    private static boolean isInQuietHours(SmartMonitorConfig config) {
        int start = Math.max(0, Math.min(23, config.quietHoursStart));
        int end = Math.max(0, Math.min(23, config.quietHoursEnd));
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (start == end) {
            return false;
        }
        if (start < end) {
            return hour >= start && hour < end;
        }
        return hour >= start || hour < end;
    }

    private static synchronized boolean isRateLimited(int maxPerMinute) {
        if (maxPerMinute <= 0) {
            return true;
        }
        long now = System.currentTimeMillis();
        long edge = now - 60_000L;
        while (!lastNotificationTimes.isEmpty() && lastNotificationTimes.peekFirst() < edge) {
            lastNotificationTimes.removeFirst();
        }
        if (lastNotificationTimes.size() >= maxPerMinute) {
            return true;
        }
        lastNotificationTimes.addLast(now);
        return false;
    }
}
