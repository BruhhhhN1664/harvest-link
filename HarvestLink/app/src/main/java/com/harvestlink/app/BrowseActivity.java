package com.harvestlink.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class BrowseActivity extends BaseActivity {
    private final List<HarvestListing> all = new ArrayList<>();
    private SimpleAdapter<HarvestListing> adapter;
    private TextView tvEmpty;
    private EditText etMinKg;
    private Spinner spGrade;
    private Button btnReadyBy;
    private long readyBy = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_browse);
        setTitle("Browse Harvests");
        enableBack();

        tvEmpty = findViewById(R.id.tvEmpty);
        tvEmpty.setText("No harvests match your search.");
        etMinKg = findViewById(R.id.etMinKg);
        spGrade = findViewById(R.id.spGrade);
        btnReadyBy = findViewById(R.id.btnReadyBy);

        ArrayAdapter<CharSequence> ga = ArrayAdapter.createFromResource(this, R.array.grade_filter,
                android.R.layout.simple_spinner_item);
        ga.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spGrade.setAdapter(ga);

        btnReadyBy.setOnClickListener(v -> Util.pickDate(this, readyBy, ms -> {
            readyBy = ms;
            btnReadyBy.setText("Ready by: " + Util.date(ms));
        }));
        findViewById(R.id.btnApply).setOnClickListener(v -> applyFilter());
        findViewById(R.id.btnClear).setOnClickListener(v -> {
            etMinKg.setText("");
            spGrade.setSelection(0);
            readyBy = 0;
            btnReadyBy.setText("Ready by (any date)");
            applyFilter();
        });

        adapter = new SimpleAdapter<>(R.layout.item_row, (v, l) -> Rows.listing(v, l, true));
        adapter.setOnItemClick(l -> {
            Intent i = new Intent(this, ListingDetailActivity.class);
            i.putExtra(Constants.EXTRA_ID, l.id);
            startActivity(i);
        });
        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        FirebaseFirestore.getInstance().collection(Constants.LISTINGS)
                .whereEqualTo("status", Constants.LISTING_AVAILABLE).get()
                .addOnSuccessListener(snap -> {
                    all.clear();
                    for (DocumentSnapshot d : snap.getDocuments()) all.add(Mapper.listing(d));
                    applyFilter();
                })
                .addOnFailureListener(e -> Util.toast(this, "Could not load harvests: " + e.getMessage()));
    }

    private void applyFilter() {
        double minKg = Util.num(etMinKg);
        int gradePos = spGrade.getSelectedItemPosition();
        String grade = gradePos > 0 ? (String) spGrade.getSelectedItem() : null;

        List<HarvestListing> out = new ArrayList<>();
        for (HarvestListing l : all) {
            if (minKg > 0 && l.quantityKg < minKg) continue;
            if (grade != null && !grade.equals(l.grade)) continue;
            if (readyBy > 0 && l.harvestDate > readyBy) continue;
            out.add(l);
        }
        out.sort((a, b) -> Long.compare(a.harvestDate, b.harvestDate));
        adapter.setItems(out);
        tvEmpty.setVisibility(out.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
