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
    public String status;
    public long createdAt;

    public HarvestListing() {}
}
