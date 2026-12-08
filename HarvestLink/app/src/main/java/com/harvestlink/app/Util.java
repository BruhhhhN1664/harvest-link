package com.harvestlink.app;

import android.app.DatePickerDialog;
import android.content.Context;
import android.widget.EditText;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class Util {
    private Util() {}

    public interface OnDate { void onDate(long millis); }

    public static String uid() { return FirebaseAuth.getInstance().getUid(); }

    public static String str(EditText e) { return e.getText().toString().trim(); }

    public static double num(EditText e) { return parse(str(e)); }

    public static double parse(String s) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception ex) {
            return -1;
        }
    }

    public static String nz(String s) { return s == null ? "" : s; }

    public static double total(double kg, double pricePerKg) { return kg * pricePerKg; }

    public static String date(long ms) {
        if (ms <= 0) return "-";
        return new SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(new Date(ms));
    }

    public static String dateTime(long ms) {
        if (ms <= 0) return "-";
        return new SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()).format(new Date(ms));
    }

    public static String peso(double v) { return String.format(Locale.US, "\u20B1%.2f", v); }

    public static String plain(double v) {
        if (v == Math.rint(v)) return String.valueOf((long) v);
        return String.format(Locale.US, "%.1f", v);
    }

    public static String kg(double v) { return plain(v) + " kg"; }

    public static void toast(Context c, String m) { Toast.makeText(c, m, Toast.LENGTH_LONG).show(); }

    public static String displayName(UserProfile p) {
        if (p == null) return "";
        String b = nz(p.businessName);
        return b.isEmpty() ? nz(p.name) : nz(p.name) + " (" + b + ")";
    }

    public static String statusLabel(String s) {
        if (s == null) return "";
        switch (s) {
            case Constants.ORDER_PENDING: return "Pending";
            case Constants.ORDER_COUNTERED: return "Counter-offer sent";
            case Constants.ORDER_AGREED: return "Agreed";
            case Constants.ORDER_DELIVERED: return "Delivered";
            case Constants.ORDER_DECLINED: return "Declined";
            case Constants.ORDER_CANCELLED: return "Cancelled";
            case Constants.LISTING_AVAILABLE: return "Available";
            case Constants.LISTING_CLOSED: return "Closed";
            default: return s;
        }
    }

    public static void pickDate(Context c, long current, OnDate cb) {
        Calendar cal = Calendar.getInstance();
        if (current > 0) cal.setTimeInMillis(current);
        new DatePickerDialog(c, (view, y, m, d) -> {
            Calendar r = Calendar.getInstance();
            r.clear();
            r.set(y, m, d, 0, 0, 0);
            cb.onDate(r.getTimeInMillis());
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }
}
