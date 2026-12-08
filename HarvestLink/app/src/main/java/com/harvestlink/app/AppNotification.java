package com.harvestlink.app;

import com.google.firebase.firestore.Exclude;

public class AppNotification {
    @Exclude public String id;
    public String userId;
    public String message;
    public String type;
    public boolean read;
    public long scheduledTime;

    public AppNotification() {}
}
