package com.harvestlink.app;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class OrderTrackingActivity extends BaseActivity {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private String orderId;
    private Order order;
    private UserProfile me;
    private TextView tvTrackingStatus, tvTrackingDetails, tvTrackingNotes;
    private Button btnUpdateTracking;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_tracking);
        setTitle("Delivery Tracking");
        enableBack();

        orderId = getIntent().getStringExtra(Constants.EXTRA_ID);
        tvTrackingStatus = findViewById(R.id.tvTrackingStatus);
        tvTrackingDetails = findViewById(R.id.tvTrackingDetails);
        tvTrackingNotes = findViewById(R.id.tvTrackingNotes);
        btnUpdateTracking = findViewById(R.id.btnUpdateTracking);

        btnUpdateTracking.setOnClickListener(v -> updateTrackingDialog());

        Session.load(false, p -> {
            me = p;
            listenOrder();
        });
    }

    private void listenOrder() {
        db.collection(Constants.ORDERS).document(orderId)
                .addSnapshotListener((d, e) -> {
                    if (e != null || d == null || !d.exists()) return;
                    order = Mapper.order(d);
                    render();
                });
    }

    private void render() {
        if (order == null || me == null) return;

        String status = order.deliveryStatus != null ? order.deliveryStatus : "preparing";
        String statusLabel = "Preparing for Harvest / Dispatch";
        if ("in_transit".equals(status)) statusLabel = "In Transit / On the Way";
        else if ("delivered".equals(status) || Constants.ORDER_DELIVERED.equals(order.status)) statusLabel = "Delivered";

        tvTrackingStatus.setText("Status: " + statusLabel);
        tvTrackingDetails.setText("Order: " + Util.nz(order.grade) + " - " + Util.kg(order.agreedKg) + "\n"
                + "Delivery Date: " + Util.date(order.deliveryDate) + "\n"
                + "Grower: " + Util.nz(order.growerName) + "\n"
                + "Buyer: " + Util.nz(order.buyerName));

        String notes = Util.nz(order.trackingNotes);
        tvTrackingNotes.setText(notes.isEmpty() ? "No logistics notes added yet." : notes);

        boolean iAmGrower = me.uid.equals(order.growerId);
        btnUpdateTracking.setVisibility(iAmGrower ? View.VISIBLE : View.GONE);
    }

    private void updateTrackingDialog() {
        View dv = getLayoutInflater().inflate(R.layout.dialog_tracking, null);
        EditText etNotes = dv.findViewById(R.id.etTrackingNotes);
        etNotes.setText(Util.nz(order.trackingNotes));

        new AlertDialog.Builder(this)
                .setTitle("Update Delivery Tracking")
                .setView(dv)
                .setPositiveButton("Set In Transit", (d, w) -> saveTracking("in_transit", etNotes.getText().toString().trim(), "is now In Transit"))
                .setNeutralButton("Set Delivered", (d, w) -> saveTracking("delivered", etNotes.getText().toString().trim(), "has been delivered"))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void saveTracking(String deliveryStatus, String notes, String action) {
        Map<String, Object> m = new HashMap<>();
        m.put("deliveryStatus", deliveryStatus);
        m.put("trackingNotes", notes);
        if ("delivered".equals(deliveryStatus)) {
            m.put("status", Constants.ORDER_DELIVERED);
        }
        m.put("updatedAt", System.currentTimeMillis());

        db.collection(Constants.ORDERS).document(orderId).update(m)
                .addOnSuccessListener(v -> {
                    order.deliveryStatus = deliveryStatus;
                    order.trackingNotes = notes;
                    if ("delivered".equals(deliveryStatus)) order.status = Constants.ORDER_DELIVERED;

                    boolean iAmGrower = me.uid.equals(order.growerId);
                    String other = iAmGrower ? order.buyerId : order.growerId;
                    Notifier.send(other, Util.displayName(me) + " updated delivery tracking: " + action + (notes.isEmpty() ? "" : " (" + notes + ")"), "tracking", System.currentTimeMillis());
                    Util.toast(this, "Delivery tracking updated.");
                })
                .addOnFailureListener(e -> Util.toast(this, "Could not update tracking: " + e.getMessage()));
    }
}
