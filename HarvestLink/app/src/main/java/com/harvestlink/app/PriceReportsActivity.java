package com.harvestlink.app;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class PriceReportsActivity extends BaseActivity {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private SimpleAdapter<PriceReport> adapter;
    private TextView tvAverage;
    private EditText etPrice, etMarket;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prices);
        setTitle("Price Reports");
        enableBack();

        tvAverage = findViewById(R.id.tvAverage);
        etPrice = findViewById(R.id.etPrice);
        etMarket = findViewById(R.id.etMarket);

        adapter = new SimpleAdapter<>(R.layout.item_row, Rows::price);
        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.btnSubmit).setOnClickListener(v -> submit());
        load();
    }

    private void submit() {
        double price = Util.num(etPrice);
        String market = Util.str(etMarket);
        if (price <= 0) { etPrice.setError("Enter the price per kg"); return; }
        if (market.isEmpty()) { etMarket.setError("Enter the market or place"); return; }

        Session.load(false, p -> {
            if (p == null) { Util.toast(this, "Could not load your profile. Try again."); return; }
            PriceReport r = new PriceReport();
            r.userId = p.uid;
            r.userName = Util.displayName(p);
            r.pricePerKg = price;
            r.market = market;
            r.date = System.currentTimeMillis();
            db.collection(Constants.PRICES).add(r).addOnSuccessListener(ref -> {
                etPrice.setText("");
                etMarket.setText("");
                Util.toast(this, "Price report added");
                load();
            }).addOnFailureListener(e -> Util.toast(this, "Could not save: " + e.getMessage()));
        });
    }

    private void load() {
        db.collection(Constants.PRICES).orderBy("date", Query.Direction.DESCENDING).limit(50).get()
                .addOnSuccessListener(snap -> {
                    List<PriceReport> list = new ArrayList<>();
                    double sum = 0;
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        PriceReport r = Mapper.report(d);
                        list.add(r);
                        sum += r.pricePerKg;
                    }
                    adapter.setItems(list);
                    tvAverage.setText(list.isEmpty()
                            ? "No price reports yet. Be the first to add one."
                            : "Average of the latest " + list.size() + " reports: "
                            + Util.peso(sum / list.size()) + " per kg");
                })
                .addOnFailureListener(e -> Util.toast(this, "Could not load prices: " + e.getMessage()));
    }
}
