package com.harvestlink.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class OrdersActivity extends BaseActivity {
    private final List<Order> all = new ArrayList<>();
    private SimpleAdapter<Order> adapter;
    private TextView tvEmpty;
    private Button btnActive, btnHistory;
    private boolean iAmGrower = false;
    private boolean showHistory = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_orders);
        enableBack();

        tvEmpty = findViewById(R.id.tvEmpty);
        btnActive = findViewById(R.id.btnActive);
        btnHistory = findViewById(R.id.btnHistory);

        adapter = new SimpleAdapter<>(R.layout.item_row, (v, o) -> Rows.order(v, o, iAmGrower));
        adapter.setOnItemClick(o -> {
            Intent i = new Intent(this, OrderDetailActivity.class);
            i.putExtra(Constants.EXTRA_ID, o.id);
            startActivity(i);
        });
        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        btnActive.setOnClickListener(v -> { showHistory = false; refreshList(); });
        btnHistory.setOnClickListener(v -> { showHistory = true; refreshList(); });
    }

    @Override
    protected void onResume() {
        super.onResume();
        Session.load(false, p -> {
            if (p == null) { Util.toast(this, "Could not load your profile."); return; }
            iAmGrower = Constants.ROLE_GROWER.equals(p.role);
            setTitle(iAmGrower ? "Incoming Orders" : "My Orders");
            String field = iAmGrower ? "growerId" : "buyerId";
            FirebaseFirestore.getInstance().collection(Constants.ORDERS)
                    .whereEqualTo(field, p.uid).get()
                    .addOnSuccessListener(snap -> {
                        all.clear();
                        for (DocumentSnapshot d : snap.getDocuments()) all.add(Mapper.order(d));
                        refreshList();
                    })
                    .addOnFailureListener(e -> Util.toast(this, "Could not load orders: " + e.getMessage()));
        });
    }

    private boolean isActive(Order o) {
        return Constants.ORDER_PENDING.equals(o.status)
                || Constants.ORDER_COUNTERED.equals(o.status)
                || Constants.ORDER_AGREED.equals(o.status);
    }

    private void refreshList() {
        List<Order> out = new ArrayList<>();
        for (Order o : all) {
            if (isActive(o) != showHistory) out.add(o);
        }
        out.sort((a, b) -> Long.compare(b.updatedAt, a.updatedAt));
        adapter.setItems(out);

        btnActive.setEnabled(showHistory);     // the selected tab looks disabled
        btnHistory.setEnabled(!showHistory);
        tvEmpty.setText(showHistory ? "No past orders yet." : "No active orders.");
        tvEmpty.setVisibility(out.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
