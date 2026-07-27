package com.example.finalproject.util;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Lightweight session manager to cache the current user's UID locally.
 * Avoids async Firebase calls on every DB write that needs owner_uid.
 */
public class SessionManager {

    private static final String PREFS_NAME = "FoodieHub_Session";
    private static final String KEY_UID = "current_uid";
    private static final String KEY_NAME = "current_name";
    private static final String KEY_EMAIL = "current_email";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(String uid, String name, String email) {
        prefs.edit()
                .putString(KEY_UID, uid)
                .putString(KEY_NAME, name)
                .putString(KEY_EMAIL, email)
                .apply();
    }

    public String getUid() {
        return prefs.getString(KEY_UID, null);
    }

    public String getName() {
        return prefs.getString(KEY_NAME, null);
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, null);
    }

    public boolean isLoggedIn() {
        return prefs.contains(KEY_UID);
    }

    public void clearSession() {
        prefs.edit().clear().apply();
    }
}