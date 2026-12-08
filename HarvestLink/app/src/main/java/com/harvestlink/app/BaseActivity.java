package com.harvestlink.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashSet;
import java.util.Set;

public abstract class BaseActivity extends AppCompatActivity {
    private static final long SESSION_START = System.currentTimeMillis();
    private static final Set<String> notifiedIds = new HashSet<>();
    private static ListenerRegistration notifListener;

    protected void enableBack() {
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        startListeningNotifications();
    }

    private void startListeningNotifications() {
        String uid = Util.uid();
        if (uid == null) return;
        if (notifListener != null) return;

        notifListener = FirebaseFirestore.getInstance().collection(Constants.NOTIFS)
                .whereEqualTo("userId", uid)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) return;
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        AppNotification n = Mapper.notif(d);
                        if (n != null && n.id != null) {
                            if (!notifiedIds.contains(n.id)) {
                                notifiedIds.add(n.id);
                                if (n.scheduledTime >= SESSION_START - 5000 && !n.read) {
                                    showSystemNotification(n);
                                }
                            }
                        }
                    }
                });
    }

    private void showSystemNotification(AppNotification n) {
        Context context = getApplicationContext();
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(new NotificationChannel(
                    "harvestlink_popups", "HarvestLink Alerts", NotificationManager.IMPORTANCE_HIGH));
        }

        Intent intent = new Intent(context, NotificationsActivity.class);
        PendingIntent open = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification notification = new NotificationCompat.Builder(context, "harvestlink_popups")
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("HarvestLink Notification")
                .setContentText(Util.nz(n.message))
                .setStyle(new NotificationCompat.BigTextStyle().bigText(Util.nz(n.message)))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .build();
        nm.notify((int) (System.currentTimeMillis() % Integer.MAX_VALUE), notification);
    }
}
