package com.harvestlink.app;

import com.google.firebase.firestore.Exclude;

public class UserProfile {
    @Exclude public String uid;
    public String role;
    public String name;
    public String businessName;
    public String location;
    public String contact;
    public String email;
    public boolean verified;

    public UserProfile() {}
}
