package com.example.finalproject.data;

import android.util.Log;

import com.example.finalproject.data.remote.FirebaseRepository;
import com.example.finalproject.model.User;
import com.example.finalproject.util.SessionManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * Repository for authentication operations - wraps FirebaseAuth.
 */
public class AuthRepository {

    private static final String TAG = "AuthRepository";

    private final FirebaseAuth firebaseAuth;
    private final FirebaseRepository firebaseRepository;
    private final SessionManager sessionManager;

    public AuthRepository(FirebaseRepository firebaseRepository, SessionManager sessionManager) {
        this.firebaseAuth = FirebaseAuth.getInstance();
        this.firebaseRepository = firebaseRepository;
        this.sessionManager = sessionManager;
    }

    public interface AuthCallback {
        void onSuccess(User user);
        void onError(String error);
    }

    public interface SimpleCallback {
        void onSuccess();
        void onError(String error);
    }

    /**
     * Register new user with email/password
     */
    public void register(String email, String password, String name, AuthCallback callback) {
        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser firebaseUser = authResult.getUser();
                    if (firebaseUser != null) {
                        String uid = firebaseUser.getUid();
                        // Create user profile in RTDB
                        firebaseRepository.createUserProfile(name, email, new FirebaseRepository.SyncCallback() {
                            @Override
                            public void onSuccess() {
                                User user = new User(uid, name, email);
                                sessionManager.saveSession(uid, name, email);
                                callback.onSuccess(user);
                            }
                            @Override
                            public void onError(String error) {
                                // Auth succeeded but profile creation failed
                                Log.w(TAG, "Profile creation failed: " + error);
                                User user = new User(uid, name, email);
                                sessionManager.saveSession(uid, name, email);
                                callback.onSuccess(user);
                            }
                        });
                    } else {
                        callback.onError("Registration failed: no user returned");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Registration failed", e);
                    String errorMsg = e.getMessage();
                    if (errorMsg != null && errorMsg.contains("email address is already in use")) {
                        errorMsg = "This email is already registered";
                    } else if (errorMsg != null && errorMsg.contains("weak password")) {
                        errorMsg = "Password is too weak (min 6 characters)";
                    }
                    callback.onError(errorMsg != null ? errorMsg : "Registration failed");
                });
    }

    /**
     * Login with email/password
     */
    public void login(String email, String password, AuthCallback callback) {
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser firebaseUser = authResult.getUser();
                    if (firebaseUser != null) {
                        String uid = firebaseUser.getUid();
                        String name = firebaseUser.getDisplayName();
                        if (name == null || name.isEmpty()) {
                            name = email.substring(0, email.indexOf('@'));
                        }
                        sessionManager.saveSession(uid, name, email);
                        User user = new User(uid, name, email);
                        callback.onSuccess(user);
                    } else {
                        callback.onError("Login failed: no user returned");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Login failed", e);
                    String errorMsg = e.getMessage();
                    if (errorMsg != null && (errorMsg.contains("wrong password") || errorMsg.contains("invalid credential"))) {
                        errorMsg = "Invalid email or password";
                    } else if (errorMsg != null && errorMsg.contains("user not found")) {
                        errorMsg = "No account found with this email";
                    }
                    callback.onError(errorMsg != null ? errorMsg : "Login failed");
                });
    }

    /**
     * Logout current user
     */
    public void logout(SimpleCallback callback) {
        firebaseAuth.signOut();
        sessionManager.clearSession();
        callback.onSuccess();
    }

    /**
     * Get current logged in user (from session cache)
     */
    public User getCurrentUser() {
        if (!sessionManager.isLoggedIn()) {
            return null;
        }
        return new User(
                sessionManager.getUid(),
                sessionManager.getName(),
                sessionManager.getEmail()
        );
    }

    /**
     * Check if user is currently logged in (Firebase + session)
     */
    public boolean isLoggedIn() {
        return firebaseAuth.getCurrentUser() != null && sessionManager.isLoggedIn();
    }

    /**
     * Refresh session from Firebase (e.g., after app restart)
     */
    public void refreshSession(SimpleCallback callback) {
        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
        if (firebaseUser != null) {
            String uid = firebaseUser.getUid();
            String email = firebaseUser.getEmail();
            String name = firebaseUser.getDisplayName();
            if (name == null || name.isEmpty()) {
                name = email != null ? email.substring(0, email.indexOf('@')) : "User";
            }
            sessionManager.saveSession(uid, name, email != null ? email : "");
            callback.onSuccess();
        } else {
            sessionManager.clearSession();
            callback.onError("No active session");
        }
    }
}