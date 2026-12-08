package com.harvestlink.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class ChatsActivity extends BaseActivity {
    private final List<Order> all = new ArrayList<>();
    private SimpleAdapter<Order> adapter;
    private TextView tvEmpty;
    private boolean iAmGrower = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_orders);
        enableBack();

        tvEmpty = findViewById(R.id.tvEmpty);
        findViewById(R.id.btnActive).setVisibility(View.GONE);
        findViewById(R.id.btnHistory).setVisibility(View.GONE);

        adapter = new SimpleAdapter<>(R.layout.item_row, (v, o) -> {
            String person = iAmGrower ? "Buyer: " + Util.nz(o.buyerName) : "Grower: " + Util.nz(o.growerName);
            String details = Util.nz(o.grade) + " - " + Util.kg(o.agreedKg) + " at " + Util.peso(o.agreedPrice) + "/kg";
            Rows.set(v, R.id.tvTitle, person);
            Rows.set(v, R.id.tvLine1, details);
            Rows.set(v, R.id.tvLine2, "Status: " + Util.statusLabel(o.status) + "  |  Tap to open chat");
            Rows.set(v, R.id.tvBadge, "");
        });

        adapter.setOnItemClick(o -> {
            Intent i = new Intent(this, OrderChatActivity.class);
            i.putExtra(Constants.EXTRA_ID, o.id);
            startActivity(i);
        });

        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Session.load(false, p -> {
            if (p == null) return;
            iAmGrower = Constants.ROLE_GROWER.equals(p.role);
            setTitle(iAmGrower ? "Chats with Buyers" : "Chats with Growers");
            String field = iAmGrower ? "growerId" : "buyerId";
            FirebaseFirestore.getInstance().collection(Constants.ORDERS)
                    .whereEqualTo(field, p.uid).get()
                    .addOnSuccessListener(snap -> {
                        all.clear();
                        for (DocumentSnapshot d : snap.getDocuments()) all.add(Mapper.order(d));
                        all.sort((a, b) -> Long.compare(b.updatedAt, a.updatedAt));
                        adapter.setItems(all);
                        tvEmpty.setText("No orders or chats yet.");
                        tvEmpty.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);
                    })
                    .addOnFailureListener(e -> Util.toast(this, "Could not load chats: " + e.getMessage()));
        });
    }
}
