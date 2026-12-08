package com.harvestlink.app;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.appcompat.app.AlertDialog;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class ListingFormActivity extends BaseActivity {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private EditText etQty, etPrice;
    private Spinner spGrade;
    private Button btnDate, btnDelete;
    private CheckBox cbClosed;

    private String listingId;
    private HarvestListing existing;
    private long harvestDate = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_listing_form);
        enableBack();

        listingId = getIntent().getStringExtra(Constants.EXTRA_ID);
        setTitle(listingId == null ? "New Harvest Listing" : "Edit Harvest Listing");

        etQty = findViewById(R.id.etQty);
        etPrice = findViewById(R.id.etPrice);
        spGrade = findViewById(R.id.spGrade);
        btnDate = findViewById(R.id.btnDate);
        btnDelete = findViewById(R.id.btnDelete);
        cbClosed = findViewById(R.id.cbClosed);

        ArrayAdapter<CharSequence> ga = ArrayAdapter.createFromResource(this, R.array.grades,
                android.R.layout.simple_spinner_item);
        ga.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spGrade.setAdapter(ga);

        btnDate.setOnClickListener(v -> Util.pickDate(this, harvestDate, ms -> {
            harvestDate = ms;
            btnDate.setText("Harvest date: " + Util.date(ms));
        }));
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
        btnDelete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete listing?")
                .setMessage("This removes the listing permanently.")
                .setPositiveButton("Delete", (d, w) -> delete())
                .setNegativeButton("Keep", null)
                .show());

        if (listingId != null) {
            btnDelete.setVisibility(View.VISIBLE);
            db.collection(Constants.LISTINGS).document(listingId).get().addOnSuccessListener(d -> {
                existing = Mapper.listing(d);
                if (existing == null) return;
                etQty.setText(Util.plain(existing.quantityKg));
                etPrice.setText(Util.plain(existing.askingPrice));
                String[] grades = getResources().getStringArray(R.array.grades);
                for (int i = 0; i < grades.length; i++) {
                    if (grades[i].equals(existing.grade)) spGrade.setSelection(i);
                }
                harvestDate = existing.harvestDate;
                btnDate.setText("Harvest date: " + Util.date(harvestDate));
                cbClosed.setChecked(Constants.LISTING_CLOSED.equals(existing.status));
            });
        }
    }

    private void save() {
        double qty = Util.num(etQty);
        double price = Util.num(etPrice);
        if (qty <= 0) { etQty.setError("Enter the quantity in kg"); return; }
        if (price <= 0) { etPrice.setError("Enter the asking price per kg"); return; }
        if (harvestDate == 0) { Util.toast(this, "Pick the expected harvest date"); return; }

        Session.load(false, p -> {
            if (p == null) { Util.toast(this, "Could not load your profile. Try again."); return; }

            boolean isNew = existing == null;
            long oldDate = isNew ? 0 : existing.harvestDate;
            HarvestListing l = isNew ? new HarvestListing() : existing;
            l.growerId = p.uid;
            l.growerName = Util.displayName(p);
            l.location = p.location;
            l.quantityKg = qty;
            l.grade = (String) spGrade.getSelectedItem();
            l.harvestDate = harvestDate;
            l.askingPrice = price;
            l.status = cbClosed.isChecked() ? Constants.LISTING_CLOSED : Constants.LISTING_AVAILABLE;
            if (isNew) l.createdAt = System.currentTimeMillis();

            DocumentReference ref = isNew
                    ? db.collection(Constants.LISTINGS).document()
                    : db.collection(Constants.LISTINGS).document(listingId);

            ref.set(l).addOnSuccessListener(v -> {
                String key = "listing_" + ref.getId();
                if (Constants.LISTING_CLOSED.equals(l.status)) {
                    Reminders.cancel(getApplicationContext(), key);
                } else {
                    long t = Reminders.dayBefore8am(l.harvestDate);
                    String msg = Util.kg(l.quantityKg) + " of tomatoes (" + l.grade + ") are due for harvest.";
                    Reminders.schedule(getApplicationContext(), key, t, "Harvest tomorrow", msg);
                    if (t > System.currentTimeMillis() && (isNew || oldDate != l.harvestDate)) {
                        Notifier.send(p.uid, "Harvest tomorrow: " + msg, "reminder", t);
                    }
                }
                Util.toast(this, "Listing saved");
                finish();
            }).addOnFailureListener(e -> Util.toast(this, "Could not save: " + e.getMessage()));
        });
    }

    private void delete() {
        db.collection(Constants.LISTINGS).document(listingId).delete()
                .addOnSuccessListener(v -> {
                    Reminders.cancel(getApplicationContext(), "listing_" + listingId);
                    Util.toast(this, "Listing deleted");
                    finish();
                })
                .addOnFailureListener(e -> Util.toast(this, "Could not delete: " + e.getMessage()));
    }
}
