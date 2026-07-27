package com.example.finalproject.data.remote;

import android.util.Log;

import com.example.finalproject.util.SessionManager;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * Repository for Firebase Authentication operations
 */
public class AuthRepository {

    private static final String TAG = "AuthRepository";

    private final FirebaseAuth auth;
    private final FirebaseRepository firebaseRepository;
    private final SessionManager sessionManager;

    public AuthRepository(FirebaseRepository firebaseRepository, SessionManager sessionManager) {
        this.auth = FirebaseAuth.getInstance();
        this.firebaseRepository = firebaseRepository;
        this.sessionManager = sessionManager;
    }

    // ==================== Callbacks ====================

    public interface AuthCallback {
        void onSuccess(FirebaseUser user);
        void onError(String error);
    }

    public interface ResetPasswordCallback {
        void onSuccess();
        void onError(String error);
    }

    // ==================== Auth Operations ====================

    public void register(String email, String password, String name, AuthCallback callback) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user != null) {
                        // Create user profile in Realtime Database
                        firebaseRepository.createUserProfile(name, email, new FirebaseRepository.SyncCallback() {
                            @Override
                            public void onSuccess() {
                                // Save session locally
                                sessionManager.saveSession(user.getUid(), name, email);
                                callback.onSuccess(user);
                            }

                            @Override
                            public void onError(String error) {
                                Log.e(TAG, "Create user profile failed: " + error);
                                // Still save session even if profile creation fails
                                sessionManager.saveSession(user.getUid(), name, email);
                                callback.onSuccess(user);
                            }
                        });
                    } else {
                        callback.onError("Registration failed: no user returned");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Registration failed", e);
                    callback.onError(getAuthErrorMessage(e));
                });
    }

    public void login(String email, String password, AuthCallback callback) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user != null) {
                        // Fetch user profile from RTDB to get name
                        firebaseRepository.fetchUserProfile(user.getUid(), new FirebaseRepository.OnProfileFetchListener() {
                            @Override
                            public void onSuccess(String name) {
                                sessionManager.saveSession(user.getUid(), name, user.getEmail());
                                callback.onSuccess(user);
                            }

                            @Override
                            public void onError(String error) {
                                // If profile fetch fails, use email as name
                                sessionManager.saveSession(user.getUid(), email, user.getEmail());
                                callback.onSuccess(user);
                            }
                        });
                    } else {
                        callback.onError("Login failed: no user returned");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Login failed", e);
                    callback.onError(getAuthErrorMessage(e));
                });
    }

    public void logout() {
        auth.signOut();
        sessionManager.clearSession();
    }

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public boolean isLoggedIn() {
        return auth.getCurrentUser() != null || sessionManager.isLoggedIn();
    }

    public void sendPasswordResetEmail(String email, ResetPasswordCallback callback) {
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> {
                    if (callback != null) {
                        callback.onSuccess();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Password reset failed", e);
                    if (callback != null) {
                        callback.onError(getAuthErrorMessage(e));
                    }
                });
    }

    // ==================== Helpers ====================

    private String getAuthErrorMessage(Exception e) {
        String message = e.getMessage();
        if (message == null) return "Authentication failed";

        if (message.contains("email address is already in use")) {
            return "This email is already registered";
        } else if (message.contains("weak password")) {
            return "Password should be at least 6 characters";
        } else if (message.contains("invalid email")) {
            return "Invalid email address";
        } else if (message.contains("wrong password") || message.contains("INVALID_LOGIN_CREDENTIALS")) {
            return "Incorrect email or password";
        } else if (message.contains("user not found")) {
            return "No account found with this email";
        } else if (message.contains("network error") || message.contains("connection")) {
            return "Network error. Please check your connection";
        } else if (message.contains("too many requests")) {
            return "Too many attempts. Please try again later";
        }
        return message;
    }
}