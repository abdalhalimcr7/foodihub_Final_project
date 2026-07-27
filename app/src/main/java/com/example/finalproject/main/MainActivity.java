package com.example.finalproject.main;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.finalproject.R;
import com.example.finalproject.ui.favorites.FavoritesFragment;
import com.example.finalproject.ui.home.HomeFragment;
import com.example.finalproject.ui.myrecipes.MyRecipesFragment;
import com.example.finalproject.ui.profile.ProfileFragment;
import com.example.finalproject.util.SessionManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Main Activity - Hosts bottom navigation and 4 fragments
 */
public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigationView;
    private SessionManager sessionManager;
    private Toolbar toolbar;

    // Fragments
    private HomeFragment homeFragment;
    private FavoritesFragment favoritesFragment;
    private MyRecipesFragment myRecipesFragment;
    private ProfileFragment profileFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Enable edge-to-edge but handle insets properly for bottom navigation
        getWindow().setDecorFitsSystemWindows(false);
        setContentView(R.layout.activity_main);

        sessionManager = new SessionManager(this);

        // Check if logged in
        if (!sessionManager.isLoggedIn()) {
            startActivity(new android.content.Intent(this, com.example.finalproject.auth.AuthActivity.class));
            finish();
            return;
        }

        initViews();
        setupToolbar();
        initFragments();
        setupBottomNavigation();
        setupWindowInsets();

        // Show home fragment by default
        showFragment(homeFragment);
    }

    private void initViews() {
        bottomNavigationView = findViewById(R.id.bottomNavigationView);
        toolbar = findViewById(R.id.toolbar);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(true);
        }
    }

    private void initFragments() {
        homeFragment = new HomeFragment();
        favoritesFragment = new FavoritesFragment();
        myRecipesFragment = new MyRecipesFragment();
        profileFragment = new ProfileFragment();
    }

    private void setupBottomNavigation() {
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                showFragment(homeFragment);
                return true;
            } else if (itemId == R.id.nav_favorites) {
                showFragment(favoritesFragment);
                return true;
            } else if (itemId == R.id.nav_my_recipes) {
                showFragment(myRecipesFragment);
                return true;
            } else if (itemId == R.id.nav_profile) {
                showFragment(profileFragment);
                return true;
            }
            return false;
        });
    }

    private void setupWindowInsets() {
        View rootView = findViewById(R.id.main);
        if (rootView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
                // Apply top inset (status bar) to the root view padding
                int topInset = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
                // Apply bottom inset (navigation bar) to bottom navigation
                int bottomInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
                
                v.setPadding(v.getPaddingLeft(), topInset, v.getPaddingRight(), v.getPaddingBottom());
                
                // Add bottom padding to bottom navigation to clear system navigation bar
                if (bottomNavigationView != null) {
                    bottomNavigationView.setPadding(
                            bottomNavigationView.getPaddingLeft(),
                            bottomNavigationView.getPaddingTop(),
                            bottomNavigationView.getPaddingRight(),
                            bottomInset
                    );
                }
                
                return insets.consumeSystemWindowInsets();
            });
        }
        
        // Ensure navigation bar is visible and not transparent
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.show(WindowInsets.Type.navigationBars());
            }
        }
    }

    private void showFragment(Fragment fragment) {
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction ft = fm.beginTransaction();
        
        // Hide all fragments
        if (homeFragment.isAdded()) ft.hide(homeFragment);
        if (favoritesFragment.isAdded()) ft.hide(favoritesFragment);
        if (myRecipesFragment.isAdded()) ft.hide(myRecipesFragment);
        if (profileFragment.isAdded()) ft.hide(profileFragment);
        
        // Show selected fragment
        if (fragment.isAdded()) {
            ft.show(fragment);
        } else {
            ft.add(R.id.fragmentContainer, fragment, fragment.getClass().getSimpleName());
        }
        
        ft.commit();
    }
}