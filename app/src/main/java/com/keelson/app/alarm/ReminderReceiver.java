package com.keelson.app.alarm;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.keelson.app.R;
import com.keelson.app.store.Store;
import com.keelson.app.ui.screen.HomeActivity;

/** Shows a reminder unless today's goal is already met, then arms the next one. */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // Arm tomorrow first so a failure below can never end the chain.
        Reminder.schedule(context);
        com.keelson.app.store.Progress p = Store.get(context);
        long now = System.currentTimeMillis();
        String text = Reminder.message(p, now);
        if (text == null) return;
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Reminder.ensureChannel(context);
        PendingIntent open = PendingIntent.getActivity(context, 0, new Intent(context, HomeActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(context, Reminder.CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_tick)
                .setContentTitle(text)
                .setContentText(Reminder.subtext(p.remindAt, now, p.zone))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build();
        nm.notify(1, n);
    }
}
