package com.harvestlink.app;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.List;

public class AdminActivity extends BaseActivity {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private SimpleAdapter<UserProfile> adapter;
    private TextView tvStats, tvEmpty;
    private long users = -1, listings = -1, orders = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);
        setTitle("Administrator");
        enableBack();

        tvStats = findViewById(R.id.tvStats);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvEmpty.setText("No accounts are waiting for verification.");

        adapter = new SimpleAdapter<>(R.layout.item_row, Rows::user);
        adapter.setOnItemClick(u -> new AlertDialog.Builder(this)
                .setTitle("Verify account?")
                .setMessage(Util.nz(u.name) + " (" + Util.nz(u.role) + ")\n" + Util.nz(u.businessName)
                        + "\n" + Util.nz(u.contact))
                .setPositiveButton("Verify", (d, w) -> verify(u))
                .setNegativeButton("Not yet", null)
                .show());
        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.btnAddSample).setOnClickListener(v -> addSample());
        findViewById(R.id.btnRemoveSample).setOnClickListener(v -> removeSample());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPending();
        loadStats();
    }

    private void loadPending() {
        db.collection(Constants.USERS).whereEqualTo("verified", false).get()
                .addOnSuccessListener(snap -> {
                    List<UserProfile> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        UserProfile u = Mapper.user(d);
                        if (u != null && !Constants.ROLE_ADMIN.equals(u.role)) list.add(u);
                    }
                    adapter.setItems(list);
                    tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> Util.toast(this, "Could not load accounts: " + e.getMessage()));
    }

    private void verify(UserProfile u) {
        db.collection(Constants.USERS).document(u.uid).update("verified", true)
                .addOnSuccessListener(v -> {
                    Notifier.send(u.uid, "Your account has been verified. You can now use HarvestLink.",
                            "account", System.currentTimeMillis());
                    Util.toast(this, "Account verified");
                    loadPending();
                    loadStats();
                })
                .addOnFailureListener(e -> Util.toast(this, "Could not verify: " + e.getMessage()));
    }

    private void loadStats() {
        db.collection(Constants.USERS).count().get(AggregateSource.SERVER)
                .addOnSuccessListener(r -> { users = r.getCount(); showStats(); });
        db.collection(Constants.LISTINGS).count().get(AggregateSource.SERVER)
                .addOnSuccessListener(r -> { listings = r.getCount(); showStats(); });
        db.collection(Constants.ORDERS).count().get(AggregateSource.SERVER)
                .addOnSuccessListener(r -> { orders = r.getCount(); showStats(); });
    }

    private void showStats() {
        tvStats.setText("Test use so far:  accounts " + (users < 0 ? "?" : users)
                + "  |  listings " + (listings < 0 ? "?" : listings)
                + "  |  orders " + (orders < 0 ? "?" : orders));
    }

    private void addSample() {
        String[] grades = {"Grade A", "Grade B", "Grade C"};
        double[] kgs = {50, 120, 80};
        double[] prices = {42, 38, 35};
        int[] days = {3, 7, 10};
        long now = System.currentTimeMillis();

        WriteBatch batch = db.batch();
        for (int i = 0; i < 3; i++) {
            HarvestListing l = new HarvestListing();
            l.growerId = Constants.SAMPLE_OWNER;
            l.growerName = "Sample Grower (test data)";
            l.location = "Sample barangay, Malaybalay City";
            l.quantityKg = kgs[i];
            l.grade = grades[i];
            l.askingPrice = prices[i];
            l.harvestDate = now + days[i] * 24L * 60 * 60 * 1000;
            l.status = Constants.LISTING_AVAILABLE;
            l.createdAt = now;
            batch.set(db.collection(Constants.LISTINGS).document(), l);
        }
        batch.commit()
                .addOnSuccessListener(v -> { Util.toast(this, "3 sample listings added"); loadStats(); })
                .addOnFailureListener(e -> Util.toast(this, "Could not add samples: " + e.getMessage()));
    }

    private void removeSample() {
        db.collection(Constants.LISTINGS).whereEqualTo("growerId", Constants.SAMPLE_OWNER).get()
                .addOnSuccessListener(listingSnap ->
                        db.collection(Constants.ORDERS).whereEqualTo("growerId", Constants.SAMPLE_OWNER).get()
                                .addOnSuccessListener(orderSnap -> {
                                    WriteBatch batch = db.batch();
                                    for (DocumentSnapshot d : listingSnap.getDocuments()) batch.delete(d.getReference());
                                    for (DocumentSnapshot d : orderSnap.getDocuments()) batch.delete(d.getReference());
                                    batch.commit().addOnSuccessListener(v -> {
                                        Util.toast(this, "Sample data removed");
                                        loadStats();
                                    });
                                }))
                .addOnFailureListener(e -> Util.toast(this, "Could not remove samples: " + e.getMessage()));
    }
}
