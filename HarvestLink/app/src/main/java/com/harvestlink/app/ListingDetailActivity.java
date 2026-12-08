package com.harvestlink.app;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.google.firebase.firestore.FirebaseFirestore;

public class ListingDetailActivity extends BaseActivity {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private HarvestListing listing;
    private TextView tvInfo;
    private EditText etKg, etPrice, etNotes;
    private Spinner spPayment;
    private Button btnDelivery, btnSubmit;
    private long deliveryDate = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_listing_detail);
        setTitle("Harvest Listing");
        enableBack();

        tvInfo = findViewById(R.id.tvInfo);
        etKg = findViewById(R.id.etKg);
        etPrice = findViewById(R.id.etPrice);
        etNotes = findViewById(R.id.etNotes);
        spPayment = findViewById(R.id.spPayment);
        btnDelivery = findViewById(R.id.btnDelivery);
        btnSubmit = findViewById(R.id.btnSubmit);

        ArrayAdapter<CharSequence> pa = ArrayAdapter.createFromResource(this, R.array.payment_terms,
                android.R.layout.simple_spinner_item);
        pa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPayment.setAdapter(pa);

        btnDelivery.setOnClickListener(v -> Util.pickDate(this, deliveryDate, ms -> {
            deliveryDate = ms;
            btnDelivery.setText("Delivery date: " + Util.date(ms));
        }));
        btnSubmit.setOnClickListener(v -> submit());
        btnSubmit.setEnabled(false);

        String id = getIntent().getStringExtra(Constants.EXTRA_ID);
        db.collection(Constants.LISTINGS).document(id).get().addOnSuccessListener(d -> {
            listing = Mapper.listing(d);
            if (listing == null) {
                tvInfo.setText("This listing no longer exists.");
                return;
            }
            tvInfo.setText(Util.kg(listing.quantityKg) + " - " + Util.nz(listing.grade)
                    + "\nGrower: " + Util.nz(listing.growerName)
                    + "\nLocation: " + Util.nz(listing.location)
                    + "\nExpected harvest: " + Util.date(listing.harvestDate)
                    + "\nAsking price: " + Util.peso(listing.askingPrice) + " per kg");
            etPrice.setText(Util.plain(listing.askingPrice));
            btnSubmit.setEnabled(true);
        }).addOnFailureListener(e -> Util.toast(this, "Could not load listing: " + e.getMessage()));
    }

    private void submit() {
        double kg = Util.num(etKg);
        double price = Util.num(etPrice);
        if (kg <= 0 || kg > listing.quantityKg) {
            etKg.setError("Enter between 1 and " + Util.plain(listing.quantityKg) + " kg");
            return;
        }
        if (price <= 0) { etPrice.setError("Enter your proposed price per kg"); return; }
        if (deliveryDate == 0) { Util.toast(this, "Pick a delivery date"); return; }

        btnSubmit.setEnabled(false);
        Session.load(false, p -> {
            if (p == null) {
                btnSubmit.setEnabled(true);
                Util.toast(this, "Could not load your profile. Try again.");
                return;
            }
            long now = System.currentTimeMillis();
            Order o = new Order();
            o.listingId = listing.id;
            o.growerId = listing.growerId;
            o.buyerId = p.uid;
            o.growerName = listing.growerName;
            o.buyerName = Util.displayName(p);
            o.grade = listing.grade;
            o.requestedKg = kg;
            o.proposedPrice = price;
            o.agreedKg = kg;
            o.agreedPrice = price;
            o.deliveryDate = deliveryDate;
            o.paymentTerms = (String) spPayment.getSelectedItem();
            o.qualityNotes = Util.str(etNotes);
            o.status = Constants.ORDER_PENDING;
            o.createdAt = now;
            o.updatedAt = now;

            db.collection(Constants.ORDERS).add(o).addOnSuccessListener(ref -> {
                Notifier.send(listing.growerId, "New order request from " + o.buyerName + ": "
                        + Util.kg(kg) + " at " + Util.peso(price) + "/kg.", "order", now);
                Util.toast(this, "Order request sent to the grower");
                finish();
            }).addOnFailureListener(e -> {
                btnSubmit.setEnabled(true);
                Util.toast(this, "Could not send order: " + e.getMessage());
            });
        });
    }
}
