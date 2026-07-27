package com.example.finalproject.auth;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.example.finalproject.R;
import com.example.finalproject.data.remote.AuthRepository;
import com.example.finalproject.data.remote.FirebaseRepository;
import com.example.finalproject.util.SessionManager;

public class AuthActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private AuthRepository authRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);

        sessionManager = new SessionManager(this);
        FirebaseRepository firebaseRepository = new FirebaseRepository(sessionManager);
        authRepository = new AuthRepository(firebaseRepository, sessionManager);

        // Check if already logged in (shouldn't happen, but safety check)
        if (sessionManager.isLoggedIn()) {
            navigateToMain();
            finish();
            return;
        }

        // Show Login fragment by default
        if (savedInstanceState == null) {
            showLoginFragment();
        }
    }

    public void showLoginFragment() {
        Fragment loginFragment = new LoginFragment();
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.replace(R.id.authContainer, loginFragment);
        transaction.commit();
    }

    public void showRegisterFragment() {
        Fragment registerFragment = new RegisterFragment();
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.replace(R.id.authContainer, registerFragment);
        transaction.addToBackStack(null);
        transaction.commit();
    }

    public void navigateToMain() {
        startActivity(new android.content.Intent(this, com.example.finalproject.main.MainActivity.class));
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public AuthRepository getAuthRepository() {
        return authRepository;
    }
}