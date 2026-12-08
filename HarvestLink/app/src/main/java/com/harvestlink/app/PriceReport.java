package com.harvestlink.app;

import com.google.firebase.firestore.Exclude;

public class PriceReport {
    @Exclude public String id;
    public String userId;
    public String userName;
    public double pricePerKg;
    public long date;
    public String market;

    public PriceReport() {}
}
