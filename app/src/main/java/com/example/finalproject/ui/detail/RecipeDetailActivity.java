package com.example.finalproject.ui.detail;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.widget.NestedScrollView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.example.finalproject.R;
import com.example.finalproject.data.RecipeRepository;
import com.example.finalproject.data.local.DBHelper;
import com.example.finalproject.data.local.FavoriteDao;
import com.example.finalproject.data.local.MyRecipeDao;
import com.example.finalproject.data.remote.FirebaseRepository;
import com.example.finalproject.data.remote.MealDbApi;
import com.example.finalproject.model.Recipe;
import com.example.finalproject.util.SessionManager;

/**
 * Recipe Detail Activity - Shows full recipe details
 */
public class RecipeDetailActivity extends AppCompatActivity {

    // UI
    private Toolbar toolbar;
    private ImageView ivRecipeImage;
    private TextView tvRecipeTitle, tvRecipeCategory, tvRecipeArea;
    private TextView tvIngredients, tvInstructions;
    private ProgressBar progressBar;
    private NestedScrollView scrollView;
    private LinearLayout errorState;
    private TextView tvErrorMessage;
    private Button btnRetry;

    // Data
    private String recipeId;
    private boolean isUserCreated;
    private Recipe currentRecipe;
    private boolean isFavorite = false;
    private MenuItem favoriteMenuItem;
    private RecipeRepository recipeRepository;
    private MealDbApi mealDbApi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recipe_detail);

        // Get intent extras
        recipeId = getIntent().getStringExtra("recipe_id");
        isUserCreated = getIntent().getBooleanExtra("is_user_created", false);

        initViews();
        initRepository();
        setupToolbar();
        loadRecipeDetail();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        ivRecipeImage = findViewById(R.id.ivRecipeImage);
        tvRecipeTitle = findViewById(R.id.tvRecipeTitle);
        tvRecipeCategory = findViewById(R.id.tvRecipeCategory);
        tvRecipeArea = findViewById(R.id.tvRecipeArea);
        tvIngredients = findViewById(R.id.tvIngredients);
        tvInstructions = findViewById(R.id.tvInstructions);
        progressBar = findViewById(R.id.progressBar);
        scrollView = findViewById(R.id.scrollView);
        errorState = findViewById(R.id.errorState);
        tvErrorMessage = findViewById(R.id.tvErrorMessage);
        btnRetry = findViewById(R.id.btnRetry);

        btnRetry.setOnClickListener(v -> loadRecipeDetail());
    }

    private void initRepository() {
        SessionManager sessionManager = new SessionManager(this);
        DBHelper dbHelper = DBHelper.getInstance(this);
        FavoriteDao favoriteDao = new FavoriteDao(dbHelper);
        MyRecipeDao myRecipeDao = new MyRecipeDao(dbHelper);
        mealDbApi = new MealDbApi(this);
        FirebaseRepository firebaseRepository = new FirebaseRepository(sessionManager);
        recipeRepository = new RecipeRepository(favoriteDao, myRecipeDao, mealDbApi, firebaseRepository, sessionManager);
    }

    private void setupToolbar() {
        // Check favorite status for API recipes
        if (!isUserCreated && recipeRepository != null) {
            recipeRepository.isFavorite(recipeId, isFav -> {
                if (!isFinishing() && !isDestroyed()) {
                    isFavorite = isFav;
                    if (favoriteMenuItem != null) {
                        favoriteMenuItem.setIcon(isFavorite ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_outline);
                    }
                }
            });
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_recipe_detail, menu);
        favoriteMenuItem = menu.findItem(R.id.action_favorite);
        
        if (favoriteMenuItem != null) {
            if (isUserCreated) {
                favoriteMenuItem.setVisible(false);
            } else {
                favoriteMenuItem.setIcon(isFavorite ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_outline);
            }
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        } else if (item.getItemId() == R.id.action_favorite) {
            toggleFavorite();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadRecipeDetail() {
        showLoading(true);
        hideError();

        if (isUserCreated) {
            // Load from local database
            long localId;
            try {
                localId = Long.parseLong(recipeId);
            } catch (NumberFormatException e) {
                showError("Invalid recipe ID");
                return;
            }

            recipeRepository.getMyRecipeById(localId, new RecipeRepository.RecipeCallback() {
                @Override
                public void onSuccess(Recipe recipe) {
                    if (!isFinishing() && !isDestroyed()) {
                        currentRecipe = recipe;
                        displayRecipe(recipe);
                        showLoading(false);
                    }
                }

                @Override
                public void onError(String error) {
                    if (!isFinishing() && !isDestroyed()) {
                        showLoading(false);
                        showError("Failed to load recipe: " + error);
                    }
                }
            });
        } else {
            // Load from API
            mealDbApi.fetchMealDetail(recipeId, new MealDbApi.MealDetailCallback() {
                @Override
                public void onSuccess(Recipe recipe) {
                    if (!isFinishing() && !isDestroyed()) {
                        currentRecipe = recipe;
                        displayRecipe(recipe);
                        showLoading(false);
                    }
                }

                @Override
                public void onError(String error) {
                    if (!isFinishing() && !isDestroyed()) {
                        showLoading(false);
                        showError("Failed to load recipe: " + error);
                    }
                }
            });
        }
    }

    private void displayRecipe(Recipe recipe) {
        if (recipe == null) return;

        // Set title
        tvRecipeTitle.setText(recipe.getTitle());

        // Load image
        Glide.with(this)
                .load(recipe.getThumbnailUrl())
                .apply(new RequestOptions()
                        .placeholder(R.drawable.ic_placeholder)
                        .error(R.drawable.ic_placeholder)
                        .centerCrop())
                .into(ivRecipeImage);

        // Category and Area
        if (recipe.getCategory() != null && !recipe.getCategory().isEmpty()) {
            tvRecipeCategory.setText(getString(R.string.category_label) + recipe.getCategory());
            tvRecipeCategory.setVisibility(View.VISIBLE);
            findViewById(R.id.dividerArea).setVisibility(View.VISIBLE);
        } else {
            tvRecipeCategory.setVisibility(View.GONE);
            findViewById(R.id.dividerArea).setVisibility(View.GONE);
        }

        if (recipe.getArea() != null && !recipe.getArea().isEmpty()) {
            tvRecipeArea.setText(getString(R.string.area_label) + recipe.getArea());
            tvRecipeArea.setVisibility(View.VISIBLE);
        } else {
            tvRecipeArea.setVisibility(View.GONE);
        }

        // Ingredients
        if (recipe.getIngredients() != null && !recipe.getIngredients().isEmpty()) {
            StringBuilder ingredientsText = new StringBuilder();
            for (String ingredient : recipe.getIngredients()) {
                ingredientsText.append("• ").append(ingredient).append("\n");
            }
            tvIngredients.setText(ingredientsText.toString());
        } else {
            tvIngredients.setText("No ingredients listed");
        }

        // Instructions
        if (recipe.getInstructions() != null && !recipe.getInstructions().isEmpty()) {
            tvInstructions.setText(recipe.getInstructions());
        } else {
            tvInstructions.setText("No instructions available");
        }
    }

    private void toggleFavorite() {
        if (currentRecipe == null) return;

        isFavorite = !isFavorite;
        if (favoriteMenuItem != null) {
            favoriteMenuItem.setIcon(isFavorite ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_outline);
        }

        recipeRepository.toggleFavorite(currentRecipe, new RecipeRepository.ActionCallback() {
            @Override
            public void onSuccess() {
                String message = isFavorite ? "Added to favorites" : "Removed from favorites";
                Toast.makeText(RecipeDetailActivity.this, message, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String error) {
                isFavorite = !isFavorite; // revert
                if (favoriteMenuItem != null) {
                    favoriteMenuItem.setIcon(isFavorite ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_outline);
                }
                Toast.makeText(RecipeDetailActivity.this, "Failed: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        scrollView.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void showError(String message) {
        scrollView.setVisibility(View.GONE);
        errorState.setVisibility(View.VISIBLE);
        tvErrorMessage.setText(message);
    }

    private void hideError() {
        errorState.setVisibility(View.GONE);
    }
}