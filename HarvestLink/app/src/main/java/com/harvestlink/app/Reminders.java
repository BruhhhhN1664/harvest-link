package com.harvestlink.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;

public final class Reminders {
    private Reminders() {}

    public static long dayBefore8am(long dateMillis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(dateMillis);
        c.add(Calendar.DAY_OF_YEAR, -1);
        c.set(Calendar.HOUR_OF_DAY, 8);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    private static PendingIntent intentFor(Context ctx, String key, String title, String text, int flags) {
        Intent i = new Intent(ctx, ReminderReceiver.class);
        i.putExtra("title", title);
        i.putExtra("text", text);
        return PendingIntent.getBroadcast(ctx, key.hashCode(), i, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context ctx, String key, long triggerAt, String title, String text) {
        if (triggerAt <= System.currentTimeMillis()) return;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        am.set(AlarmManager.RTC_WAKEUP, triggerAt, intentFor(ctx, key, title, text, PendingIntent.FLAG_UPDATE_CURRENT));
    }

    public static void cancel(Context ctx, String key) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        am.cancel(intentFor(ctx, key, "", "", PendingIntent.FLAG_UPDATE_CURRENT));
    }

    public static void rescheduleAll(Context context, String uid) {
        Context ctx = context.getApplicationContext();
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection(Constants.LISTINGS).whereEqualTo("growerId", uid).get().addOnSuccessListener(snap -> {
            for (DocumentSnapshot d : snap.getDocuments()) {
                HarvestListing l = Mapper.listing(d);
                if (l != null && Constants.LISTING_AVAILABLE.equals(l.status)) {
                    schedule(ctx, "listing_" + l.id, dayBefore8am(l.harvestDate), "Harvest tomorrow",
                            Util.kg(l.quantityKg) + " of tomatoes (" + Util.nz(l.grade) + ") are due for harvest.");
                }
            }
        });

        for (String field : new String[]{"growerId", "buyerId"}) {
            db.collection(Constants.ORDERS).whereEqualTo(field, uid).get().addOnSuccessListener(snap -> {
                for (DocumentSnapshot d : snap.getDocuments()) {
                    Order o = Mapper.order(d);
                    if (o != null && Constants.ORDER_AGREED.equals(o.status)) {
                        schedule(ctx, "order_" + o.id, dayBefore8am(o.deliveryDate), "Delivery tomorrow",
                                Util.kg(o.agreedKg) + " (" + Util.nz(o.grade) + ") - "
                                        + Util.nz(o.growerName) + " to " + Util.nz(o.buyerName));
                    }
                }
            });
        }
    }
}
