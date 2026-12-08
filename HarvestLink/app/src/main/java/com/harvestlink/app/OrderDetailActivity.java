package com.harvestlink.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class OrderDetailActivity extends BaseActivity {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private String orderId;
    private Order order;
    private UserProfile me;
    private TextView tvDetails;
    private Button btnAccept, btnDecline, btnCounter, btnCancel, btnDelivered;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_detail);
        setTitle("Order");
        enableBack();

        orderId = getIntent().getStringExtra(Constants.EXTRA_ID);
        tvDetails = findViewById(R.id.tvDetails);
        btnAccept = findViewById(R.id.btnAccept);
        btnDecline = findViewById(R.id.btnDecline);
        btnCounter = findViewById(R.id.btnCounter);
        btnCancel = findViewById(R.id.btnCancel);
        btnDelivered = findViewById(R.id.btnDelivered);

        Button btnChat = findViewById(R.id.btnChat);
        btnChat.setOnClickListener(v -> {
            Intent intent = new Intent(this, OrderChatActivity.class);
            intent.putExtra(Constants.EXTRA_ID, orderId);
            startActivity(intent);
        });

        Button btnTrack = findViewById(R.id.btnTrack);
        btnTrack.setOnClickListener(v -> {
            Intent intent = new Intent(this, OrderTrackingActivity.class);
            intent.putExtra(Constants.EXTRA_ID, orderId);
            startActivity(intent);
        });

        btnAccept.setOnClickListener(v -> change(Constants.ORDER_AGREED, null, null, "accepted the order"));
        btnDecline.setOnClickListener(v -> change(Constants.ORDER_DECLINED, null, null, "declined the order"));
        btnCancel.setOnClickListener(v -> change(Constants.ORDER_CANCELLED, null, null, "cancelled the order request"));
        btnDelivered.setOnClickListener(v -> change(Constants.ORDER_DELIVERED, null, null, "marked the order as delivered"));
        btnCounter.setOnClickListener(v -> counterDialog());

        Session.load(false, p -> {
            me = p;
            db.collection(Constants.ORDERS).document(orderId).get()
                    .addOnSuccessListener(d -> {
                        order = Mapper.order(d);
                        render();
                    })
                    .addOnFailureListener(e -> Util.toast(this, "Could not load order: " + e.getMessage()));
        });
    }

    private void render() {
        if (order == null || me == null) {
            tvDetails.setText("This order could not be loaded.");
            return;
        }
        boolean finalTerms = Constants.ORDER_AGREED.equals(order.status)
                || Constants.ORDER_DELIVERED.equals(order.status);

        StringBuilder s = new StringBuilder();
        s.append("Status: ").append(Util.statusLabel(order.status)).append("\n\n");
        s.append("Grower: ").append(Util.nz(order.growerName)).append("\n");
        s.append("Buyer: ").append(Util.nz(order.buyerName)).append("\n");
        s.append("Quality grade: ").append(Util.nz(order.grade)).append("\n\n");
        s.append("Original request: ").append(Util.kg(order.requestedKg))
                .append(" at ").append(Util.peso(order.proposedPrice)).append("/kg\n\n");
        s.append(finalTerms ? "AGREED TERMS\n" : "CURRENT TERMS (not final yet)\n");
        s.append("Final quantity: ").append(Util.kg(order.agreedKg)).append("\n");
        s.append("Price per kg: ").append(Util.peso(order.agreedPrice)).append("\n");
        s.append("Total: ").append(Util.peso(Util.total(order.agreedKg, order.agreedPrice))).append("\n");
        s.append("Delivery date: ").append(Util.date(order.deliveryDate)).append("\n");
        String pm = order.paymentMethod == null ? "Cash on Delivery (COD)" : order.paymentMethod;
        s.append("Payment method: ").append(pm).append("\n");
        if ("GCash".equals(pm)) {
            if (!Util.nz(order.gcashNumber).isEmpty()) {
                s.append("GCash number: ").append(order.gcashNumber).append("\n");
            }
            if (!Util.nz(order.gcashDetails).isEmpty()) {
                s.append("GCash QR Code: [Attached Picture]\n");
            }
        }
        s.append("Payment terms: ").append(Util.nz(order.paymentTerms)).append("\n");
        String notes = Util.nz(order.qualityNotes);
        s.append("Quality notes: ").append(notes.isEmpty() ? "-" : notes);
        tvDetails.setText(s.toString());

        ImageView ivOrderQr = findViewById(R.id.ivOrderQr);
        if ("GCash".equals(order.paymentMethod) && !Util.nz(order.gcashDetails).isEmpty()) {
            try {
                ivOrderQr.setImageURI(Uri.parse(order.gcashDetails));
                ivOrderQr.setVisibility(View.VISIBLE);
            } catch (Exception e) {
                ivOrderQr.setVisibility(View.GONE);
            }
        } else {
            ivOrderQr.setVisibility(View.GONE);
        }

        boolean iAmGrower = me.uid.equals(order.growerId);
        boolean iAmBuyer = me.uid.equals(order.buyerId);
        String st = order.status;

        setVisible(btnAccept, (iAmGrower && Constants.ORDER_PENDING.equals(st))
                || (iAmBuyer && Constants.ORDER_COUNTERED.equals(st)));
        btnAccept.setText(iAmBuyer ? "Accept counter-offer" : "Accept order");
        setVisible(btnCounter, iAmGrower && Constants.ORDER_PENDING.equals(st));
        setVisible(btnDecline, (iAmGrower && Constants.ORDER_PENDING.equals(st))
                || (iAmBuyer && Constants.ORDER_COUNTERED.equals(st)));
        setVisible(btnCancel, iAmBuyer && Constants.ORDER_PENDING.equals(st));
        setVisible(btnDelivered, iAmGrower && Constants.ORDER_AGREED.equals(st));
    }

    private void setVisible(View v, boolean show) {
        v.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void counterDialog() {
        View dv = getLayoutInflater().inflate(R.layout.dialog_counter, null);
        EditText etKg = dv.findViewById(R.id.etCounterKg);
        EditText etPrice = dv.findViewById(R.id.etCounterPrice);
        etKg.setText(Util.plain(order.agreedKg));
        etPrice.setText(Util.plain(order.agreedPrice));

        new AlertDialog.Builder(this)
                .setTitle("Counter-offer")
                .setView(dv)
                .setPositiveButton("Send", (d, w) -> {
                    double kg = Util.num(etKg);
                    double price = Util.num(etPrice);
                    if (kg <= 0 || price <= 0) {
                        Util.toast(this, "Enter a valid quantity and price");
                        return;
                    }
                    change(Constants.ORDER_COUNTERED, kg, price, "sent a counter-offer");
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Saves a new status (and optionally new terms), then tells the other person. */
    private void change(String status, Double kg, Double price, String action) {
        Map<String, Object> m = new HashMap<>();
        m.put("status", status);
        m.put("updatedAt", System.currentTimeMillis());
        if (kg != null) {
            m.put("agreedKg", kg);
            m.put("agreedPrice", price);
        }

        db.collection(Constants.ORDERS).document(orderId).update(m)
                .addOnSuccessListener(v -> {
                    if (kg != null) {
                        order.agreedKg = kg;
                        order.agreedPrice = price;
                    }
                    order.status = status;

                    boolean iAmGrower = me.uid.equals(order.growerId);
                    String other = iAmGrower ? order.buyerId : order.growerId;
                    Notifier.send(other, Util.displayName(me) + " " + action + " ("
                            + Util.kg(order.agreedKg) + " at " + Util.peso(order.agreedPrice) + "/kg).",
                            "order", System.currentTimeMillis());

                    if (Constants.ORDER_AGREED.equals(status)) scheduleDeliveryReminder();
                    if (Constants.ORDER_DELIVERED.equals(status)) {
                        Reminders.cancel(getApplicationContext(), "order_" + orderId);
                    }
                    render();
                })
                .addOnFailureListener(e -> Util.toast(this, "Could not update the order: " + e.getMessage()));
    }

    private void scheduleDeliveryReminder() {
        long t = Reminders.dayBefore8am(order.deliveryDate);
        if (t <= System.currentTimeMillis()) return;
        String msg = "Delivery tomorrow: " + Util.kg(order.agreedKg) + " (" + Util.nz(order.grade) + ") - "
                + Util.nz(order.growerName) + " to " + Util.nz(order.buyerName);
        Reminders.schedule(getApplicationContext(), "order_" + orderId, t, "Delivery tomorrow", msg);
        Notifier.send(order.growerId, msg, "reminder", t);
        Notifier.send(order.buyerId, msg, "reminder", t);
    }
}
