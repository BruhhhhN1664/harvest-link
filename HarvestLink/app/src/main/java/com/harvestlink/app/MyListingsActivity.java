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

public class MyListingsActivity extends BaseActivity {
    private SimpleAdapter<HarvestListing> adapter;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_listings);
        setTitle("My Harvest Listings");
        enableBack();

        tvEmpty = findViewById(R.id.tvEmpty);
        tvEmpty.setText("You have no listings yet. Tap + Add harvest listing.");

        adapter = new SimpleAdapter<>(R.layout.item_row, (v, l) -> Rows.listing(v, l, false));
        adapter.setOnItemClick(l -> {
            Intent i = new Intent(this, ListingFormActivity.class);
            i.putExtra(Constants.EXTRA_ID, l.id);
            startActivity(i);
        });
        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.btnAdd).setOnClickListener(v ->
                startActivity(new Intent(this, ListingFormActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        FirebaseFirestore.getInstance().collection(Constants.LISTINGS)
                .whereEqualTo("growerId", Util.uid()).get()
                .addOnSuccessListener(snap -> {
                    List<HarvestListing> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) list.add(Mapper.listing(d));
                    list.sort((a, b) -> Long.compare(b.createdAt, a.createdAt));
                    adapter.setItems(list);
                    tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> Util.toast(this, "Could not load listings: " + e.getMessage()));
    }
}
