package com.willay.spacewartuner;

import android.app.*;
import android.content.Context;
import android.content.Intent;

final class Status {
    static void show(Context c, String mode) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (!nm.areNotificationsEnabled()) return;
        nm.createNotificationChannel(new NotificationChannel("status", "Tuner status", NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        String text = mode == null || mode.isEmpty() ? "Daemon running" : "Mode: " + mode;
        nm.notify(1, new Notification.Builder(c, "status")
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Spacewar Tuner")
                .setContentText(text)
                .setContentIntent(open)
                .setOnlyAlertOnce(true)
                .build());
    }
}
