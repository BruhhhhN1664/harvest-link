package com.harvestlink.app;

import com.google.firebase.firestore.Exclude;

public class HarvestListing {
    @Exclude public String id;
    public String growerId;
    public String growerName;
    public String location;
    public double quantityKg;
    public String grade;
    public long harvestDate;
    public double askingPrice;
    public String acceptedPayment;     // Cash on Delivery & GCash | Cash on Delivery only | GCash only
    public String growerGcashNumber;
    public String growerGcashQr;       // image URI string
    public String status;
    public long createdAt;

    public HarvestListing() {}
}
