package com.harvestlink.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.auth.FirebaseAuth;

public class MainActivity extends BaseActivity {
    private TextView tvWelcome, tvRole, tvStatus;
    private Button btnMyListings, btnBrowse, btnOrders, btnChat, btnPrices, btnNotifs, btnAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setTitle("HarvestLink");

        tvWelcome = findViewById(R.id.tvWelcome);
        tvRole = findViewById(R.id.tvRole);
        tvStatus = findViewById(R.id.tvStatus);
        btnMyListings = findViewById(R.id.btnMyListings);
        btnBrowse = findViewById(R.id.btnBrowse);
        btnOrders = findViewById(R.id.btnOrders);
        btnChat = findViewById(R.id.btnChat);
        btnPrices = findViewById(R.id.btnPrices);
        btnNotifs = findViewById(R.id.btnNotifs);
        btnAdmin = findViewById(R.id.btnAdmin);

        btnMyListings.setOnClickListener(v -> open(MyListingsActivity.class));
        btnBrowse.setOnClickListener(v -> open(BrowseActivity.class));
        btnOrders.setOnClickListener(v -> open(OrdersActivity.class));
        btnChat.setOnClickListener(v -> open(ChatsActivity.class));
        btnPrices.setOnClickListener(v -> open(PriceReportsActivity.class));
        btnNotifs.setOnClickListener(v -> open(NotificationsActivity.class));
        btnAdmin.setOnClickListener(v -> open(AdminActivity.class));
        findViewById(R.id.btnLogout).setOnClickListener(v -> logout());

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Session.load(true, this::show);
    }

    private void open(Class<?> cls) { startActivity(new Intent(this, cls)); }

    private void logout() {
        FirebaseAuth.getInstance().signOut();
        Session.clear();
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }

    private void show(UserProfile p) {
        View[] all = {btnMyListings, btnBrowse, btnOrders, btnChat, btnPrices, btnAdmin};
        if (p == null) {
            for (View v : all) v.setVisibility(View.GONE);
            tvWelcome.setText("Welcome");
            tvRole.setText("");
            tvStatus.setText("Could not load your profile. Check your internet connection and reopen the app.");
            tvStatus.setVisibility(View.VISIBLE);
            return;
        }

        boolean admin = Constants.ROLE_ADMIN.equals(p.role);
        boolean grower = Constants.ROLE_GROWER.equals(p.role);
        boolean buyer = Constants.ROLE_BUYER.equals(p.role);
        boolean ok = p.verified || admin;

        tvWelcome.setText("Hello, " + Util.nz(p.name));
        String roleLabel = admin ? "Administrator" : grower ? "Tomato grower" : "Restaurant buyer";
        tvRole.setText(roleLabel + (Util.nz(p.businessName).isEmpty() ? "" : " - " + p.businessName));

        tvStatus.setText("Your account is waiting for verification by the study team. "
                + "You can use the app as soon as it is verified.");
        tvStatus.setVisibility(ok ? View.GONE : View.VISIBLE);

        btnMyListings.setVisibility(grower ? View.VISIBLE : View.GONE);
        btnBrowse.setVisibility(buyer ? View.VISIBLE : View.GONE);
        btnOrders.setVisibility(grower || buyer ? View.VISIBLE : View.GONE);
        btnOrders.setText(grower ? "Incoming orders" : "My orders");
        btnChat.setVisibility(grower || buyer ? View.VISIBLE : View.GONE);
        btnChat.setText(grower ? "Chats with buyers" : "Chats with growers");
        btnPrices.setVisibility(grower || buyer ? View.VISIBLE : View.GONE);
        btnAdmin.setVisibility(admin ? View.VISIBLE : View.GONE);

        btnMyListings.setEnabled(ok);
        btnBrowse.setEnabled(ok);
        btnOrders.setEnabled(ok);
        btnChat.setEnabled(ok);
        btnPrices.setEnabled(ok);

        if (ok && !admin) Reminders.rescheduleAll(getApplicationContext(), p.uid);
    }
}
