package com.harvestlink.app;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends BaseActivity {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private SimpleAdapter<AppNotification> adapter;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);
        setTitle("Reminders and Notifications");
        enableBack();

        tvEmpty = findViewById(R.id.tvEmpty);
        tvEmpty.setText("No notifications yet.");

        adapter = new SimpleAdapter<>(R.layout.item_row, Rows::notif);
        adapter.setOnItemClick(n -> {
            if (n.read) return;
            db.collection(Constants.NOTIFS).document(n.id).update("read", true)
                    .addOnSuccessListener(v -> load());
        });
        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        db.collection(Constants.NOTIFS).whereEqualTo("userId", Util.uid()).get()
                .addOnSuccessListener(snap -> {
                    List<AppNotification> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) list.add(Mapper.notif(d));
                    list.sort((a, b) -> Long.compare(b.scheduledTime, a.scheduledTime));
                    adapter.setItems(list);
                    tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> Util.toast(this, "Could not load notifications: " + e.getMessage()));
    }
}
