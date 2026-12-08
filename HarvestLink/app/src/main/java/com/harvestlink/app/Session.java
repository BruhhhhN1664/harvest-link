package com.harvestlink.app;

import com.google.firebase.firestore.FirebaseFirestore;

public final class Session {
    private Session() {}

    public interface Callback { void onReady(UserProfile profile); }

    public static UserProfile profile;

    public static void clear() { profile = null; }

    public static void load(boolean force, Callback cb) {
        String uid = Util.uid();
        if (uid == null) {
            profile = null;
            cb.onReady(null);
            return;
        }
        if (!force && profile != null && uid.equals(profile.uid)) {
            cb.onReady(profile);
            return;
        }
        FirebaseFirestore.getInstance().collection(Constants.USERS).document(uid).get()
                .addOnSuccessListener(d -> {
                    profile = d.exists() ? Mapper.user(d) : null;
                    cb.onReady(profile);
                })
                .addOnFailureListener(e -> cb.onReady(null));
    }
}
