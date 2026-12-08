package com.harvestlink.app;

import android.view.View;
import android.widget.TextView;

public final class Rows {
    private Rows() {}

    static void set(View v, int id, String text) {
        ((TextView) v.findViewById(id)).setText(text);
    }

    public static void listing(View v, HarvestListing l, boolean showGrower) {
        set(v, R.id.tvTitle, Util.kg(l.quantityKg) + " - " + Util.nz(l.grade));
        set(v, R.id.tvLine1, "Harvest: " + Util.date(l.harvestDate) + "  |  " + Util.peso(l.askingPrice) + "/kg");
        if (showGrower) {
            String loc = Util.nz(l.location);
            set(v, R.id.tvLine2, "Grower: " + Util.nz(l.growerName) + (loc.isEmpty() ? "" : " (" + loc + ")"));
        } else {
            set(v, R.id.tvLine2, "Posted " + Util.date(l.createdAt));
        }
        set(v, R.id.tvBadge, Util.statusLabel(l.status));
    }

    public static void order(View v, Order o, boolean iAmGrower) {
        set(v, R.id.tvTitle, Util.nz(o.grade) + " - " + Util.kg(o.agreedKg) + " at " + Util.peso(o.agreedPrice) + "/kg");
        set(v, R.id.tvLine1, (iAmGrower ? "Buyer: " + Util.nz(o.buyerName) : "Grower: " + Util.nz(o.growerName)));
        set(v, R.id.tvLine2, "Delivery: " + Util.date(o.deliveryDate));
        set(v, R.id.tvBadge, Util.statusLabel(o.status));
    }

    public static void price(View v, PriceReport r) {
        set(v, R.id.tvTitle, Util.peso(r.pricePerKg) + " per kg");
        set(v, R.id.tvLine1, "Market: " + Util.nz(r.market));
        set(v, R.id.tvLine2, "Reported by " + Util.nz(r.userName) + " on " + Util.date(r.date));
        set(v, R.id.tvBadge, "");
    }

    public static void notif(View v, AppNotification n) {
        boolean future = n.scheduledTime > System.currentTimeMillis();
        set(v, R.id.tvTitle, Util.nz(n.message));
        set(v, R.id.tvLine1, (future ? "Scheduled for " : "") + Util.dateTime(n.scheduledTime));
        set(v, R.id.tvLine2, Util.nz(n.type));
        set(v, R.id.tvBadge, n.read ? "" : "NEW");
    }

    public static void user(View v, UserProfile u) {
        set(v, R.id.tvTitle, Util.nz(u.name) + " (" + Util.nz(u.role) + ")");
        set(v, R.id.tvLine1, Util.nz(u.businessName) + "  " + Util.nz(u.location));
        set(v, R.id.tvLine2, Util.nz(u.contact) + "  |  " + Util.nz(u.email));
        set(v, R.id.tvBadge, "TAP TO VERIFY");
    }
}
