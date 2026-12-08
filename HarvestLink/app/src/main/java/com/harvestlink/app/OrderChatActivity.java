package com.harvestlink.app;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OrderChatActivity extends BaseActivity {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private String orderId;
    private Order order;
    private UserProfile me;
    private SimpleAdapter<ChatMessage> adapter;
    private EditText etMessage;
    private RecyclerView rvMessages;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_chat);
        setTitle("Order Chat");
        enableBack();

        orderId = getIntent().getStringExtra(Constants.EXTRA_ID);
        etMessage = findViewById(R.id.etMessage);
        Button btnSend = findViewById(R.id.btnSend);
        rvMessages = findViewById(R.id.rvMessages);

        adapter = new SimpleAdapter<>(R.layout.item_chat_message, (v, m) -> {
            Rows.set(v, R.id.tvSender, Util.nz(m.senderName));
            Rows.set(v, R.id.tvMessageText, Util.nz(m.text));
            Rows.set(v, R.id.tvTimestamp, Util.dateTime(m.timestamp));
        });

        LinearLayoutManager lm = new LinearLayoutManager(this);
        rvMessages.setLayoutManager(lm);
        rvMessages.setAdapter(adapter);

        btnSend.setOnClickListener(v -> sendMessage());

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
                    List<ChatMessage> list = order.messages != null ? order.messages : new ArrayList<>();
                    list.sort((a, b) -> Long.compare(a.timestamp, b.timestamp));
                    adapter.setItems(list);
                    if (!list.isEmpty()) {
                        rvMessages.scrollToPosition(list.size() - 1);
                    }
                });
    }

    private void sendMessage() {
        String text = etMessage.getText().toString().trim();
        if (text.isEmpty() || me == null || order == null) return;

        ChatMessage msg = new ChatMessage(me.uid, Util.displayName(me), text, System.currentTimeMillis());
        if (order.messages == null) {
            order.messages = new ArrayList<>();
        }
        order.messages.add(msg);

        Map<String, Object> update = new HashMap<>();
        update.put("messages", order.messages);
        update.put("updatedAt", System.currentTimeMillis());

        db.collection(Constants.ORDERS).document(orderId).update(update)
                .addOnSuccessListener(v -> {
                    etMessage.setText("");
                    boolean iAmGrower = me.uid.equals(order.growerId);
                    String other = iAmGrower ? order.buyerId : order.growerId;
                    Notifier.send(other, Util.displayName(me) + ": " + text, "chat", System.currentTimeMillis());
                })
                .addOnFailureListener(e -> Util.toast(this, "Could not send message: " + e.getMessage()));
    }
}
