package com.example.finalproject;

import android.app.Application;

import com.google.firebase.FirebaseApp;

/**
 * Application class - initializes Firebase
 */
public class FoodieHubApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseApp.initializeApp(this);
    }
}