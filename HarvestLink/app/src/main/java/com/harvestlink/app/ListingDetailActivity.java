package com.harvestlink.app;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.google.firebase.firestore.FirebaseFirestore;

public class ListingDetailActivity extends BaseActivity {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private HarvestListing listing;
    private TextView tvInfo;
    private EditText etKg, etPrice, etNotes, etGcashNumber;
    private Spinner spPayment, spPaymentMethod;
    private LinearLayout layoutGcash;
    private Button btnDelivery, btnSubmit;
    private ImageView ivListingGrowerQr;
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
        etGcashNumber = findViewById(R.id.etGcashNumber);
        ivListingGrowerQr = findViewById(R.id.ivListingGrowerQr);
        spPayment = findViewById(R.id.spPayment);
        spPaymentMethod = findViewById(R.id.spPaymentMethod);
        layoutGcash = findViewById(R.id.layoutGcash);
        btnDelivery = findViewById(R.id.btnDelivery);
        btnSubmit = findViewById(R.id.btnSubmit);

        ArrayAdapter<CharSequence> pa = ArrayAdapter.createFromResource(this, R.array.payment_terms,
                android.R.layout.simple_spinner_item);
        pa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPayment.setAdapter(pa);

        ArrayAdapter<CharSequence> pma = ArrayAdapter.createFromResource(this, R.array.payment_methods,
                android.R.layout.simple_spinner_item);
        pma.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPaymentMethod.setAdapter(pma);
        spPaymentMethod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                layoutGcash.setVisibility(position == 1 ? View.VISIBLE : View.GONE);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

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
            StringBuilder info = new StringBuilder();
            info.append(Util.kg(listing.quantityKg)).append(" - ").append(Util.nz(listing.grade))
                    .append("\nGrower: ").append(Util.nz(listing.growerName))
                    .append("\nLocation: ").append(Util.nz(listing.location))
                    .append("\nExpected harvest: ").append(Util.date(listing.harvestDate))
                    .append("\nAsking price: ").append(Util.peso(listing.askingPrice)).append(" per kg");
            String acceptedPay = listing.acceptedPayment == null ? "Cash on Delivery & GCash" : listing.acceptedPayment;
            info.append("\nAccepted payment: ").append(acceptedPay);
            if (listing.growerGcashNumber != null && !listing.growerGcashNumber.isEmpty()) {
                info.append("\nGrower GCash #: ").append(listing.growerGcashNumber);
            }
            tvInfo.setText(info.toString());

            if (listing.growerGcashQr != null && !listing.growerGcashQr.isEmpty()) {
                try {
                    ivListingGrowerQr.setImageURI(Uri.parse(listing.growerGcashQr));
                    ivListingGrowerQr.setVisibility(View.VISIBLE);
                } catch (Exception ignored) {}
            }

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

        String paymentMethod = spPaymentMethod.getSelectedItemPosition() == 1 ? "GCash" : "Cash on Delivery (COD)";
        String enteredGcashNum = etGcashNumber.getText().toString().trim();
        final String finalGcashNum = ("GCash".equals(paymentMethod) && enteredGcashNum.isEmpty() && listing.growerGcashNumber != null) ? listing.growerGcashNumber : enteredGcashNum;
        final String finalGcashQr = ("GCash".equals(paymentMethod) && listing.growerGcashQr != null) ? listing.growerGcashQr : "";

        if ("GCash".equals(paymentMethod) && finalGcashNum.isEmpty()) {
            etGcashNumber.setError("Enter your GCash mobile number");
            return;
        }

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
            o.paymentMethod = paymentMethod;
            o.gcashNumber = finalGcashNum;
            o.gcashDetails = finalGcashQr;
            o.qualityNotes = Util.str(etNotes);
            o.status = Constants.ORDER_PENDING;
            o.createdAt = now;
            o.updatedAt = now;

            db.collection(Constants.ORDERS).add(o).addOnSuccessListener(ref -> {
                Notifier.send(listing.growerId, "New order request from " + o.buyerName + " (" + paymentMethod + "): "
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
