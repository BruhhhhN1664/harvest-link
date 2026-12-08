package com.harvestlink.app;

import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.List;

public class Order {
    @Exclude public String id;
    public String listingId;
    public String growerId;
    public String buyerId;
    public String growerName;
    public String buyerName;
    public String grade;

    public double requestedKg;
    public double proposedPrice;

    public double agreedKg;
    public double agreedPrice;

    public long deliveryDate;
    public String paymentTerms;
    public String paymentMethod;     // COD | GCash
    public String gcashNumber;       // GCash mobile number
    public String gcashDetails;      // QR code link or notes
    public String qualityNotes;
    public String status;
    public String deliveryStatus;
    public String trackingNotes;
    public List<ChatMessage> messages = new ArrayList<>();
    public long createdAt;
    public long updatedAt;

    public Order() {}
}
