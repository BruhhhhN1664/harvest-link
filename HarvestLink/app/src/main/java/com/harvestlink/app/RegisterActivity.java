package com.harvestlink.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class RegisterActivity extends AppCompatActivity {
    private EditText etName, etBusiness, etLocation, etContact, etEmail, etPassword;
    private RadioButton rbGrower;
    private Button btnRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        setTitle("Register");
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        etName = findViewById(R.id.etName);
        etBusiness = findViewById(R.id.etBusiness);
        etLocation = findViewById(R.id.etLocation);
        etContact = findViewById(R.id.etContact);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        rbGrower = findViewById(R.id.rbGrower);
        btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(v -> register());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void register() {
        String name = Util.str(etName);
        String email = Util.str(etEmail);
        String pass = etPassword.getText().toString();
        if (name.isEmpty()) { etName.setError("Enter your name"); return; }
        if (Util.str(etLocation).isEmpty()) { etLocation.setError("Enter your location"); return; }
        if (Util.str(etContact).isEmpty()) { etContact.setError("Enter a contact number"); return; }
        if (email.isEmpty()) { etEmail.setError("Enter your email"); return; }
        if (pass.length() < 6) { etPassword.setError("At least 6 characters"); return; }

        btnRegister.setEnabled(false);
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, pass)
                .addOnSuccessListener(r -> {
                    UserProfile p = new UserProfile();
                    p.role = rbGrower.isChecked() ? Constants.ROLE_GROWER : Constants.ROLE_BUYER;
                    p.name = name;
                    p.businessName = Util.str(etBusiness);
                    p.location = Util.str(etLocation);
                    p.contact = Util.str(etContact);
                    p.email = email;
                    p.verified = false;   // the study team verifies accounts later

                    FirebaseFirestore.getInstance().collection(Constants.USERS)
                            .document(r.getUser().getUid()).set(p)
                            .addOnSuccessListener(v -> {
                                Session.clear();
                                startActivity(new Intent(this, MainActivity.class));
                                finishAffinity();
                            })
                            .addOnFailureListener(e -> {
                                btnRegister.setEnabled(true);
                                Util.toast(this, "Account created but the profile was not saved: " + e.getMessage());
                            });
                })
                .addOnFailureListener(e -> {
                    btnRegister.setEnabled(true);
                    Util.toast(this, "Registration failed: " + e.getMessage());
                });
    }
}
