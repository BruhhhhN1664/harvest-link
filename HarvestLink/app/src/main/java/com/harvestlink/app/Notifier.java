package com.harvestlink.app;

import com.google.firebase.firestore.FirebaseFirestore;

public final class Notifier {
    private Notifier() {}

    public static void send(String userId, String message, String type, long when) {
        if (userId == null || Constants.SAMPLE_OWNER.equals(userId)) return;
        AppNotification n = new AppNotification();
        n.userId = userId;
        n.message = message;
        n.type = type;
        n.read = false;
        n.scheduledTime = when;
        FirebaseFirestore.getInstance().collection(Constants.NOTIFS).add(n);
    }
}
