package com.harvestlink.app;

import com.google.firebase.firestore.DocumentSnapshot;

public final class Mapper {
    private Mapper() {}

    public static UserProfile user(DocumentSnapshot d) {
        UserProfile x = d.toObject(UserProfile.class);
        if (x != null) x.uid = d.getId();
        return x;
    }

    public static HarvestListing listing(DocumentSnapshot d) {
        HarvestListing x = d.toObject(HarvestListing.class);
        if (x != null) x.id = d.getId();
        return x;
    }

    public static Order order(DocumentSnapshot d) {
        Order x = d.toObject(Order.class);
        if (x != null) x.id = d.getId();
        return x;
    }

    public static PriceReport report(DocumentSnapshot d) {
        PriceReport x = d.toObject(PriceReport.class);
        if (x != null) x.id = d.getId();
        return x;
    }

    public static AppNotification notif(DocumentSnapshot d) {
        AppNotification x = d.toObject(AppNotification.class);
        if (x != null) x.id = d.getId();
        return x;
    }
}
