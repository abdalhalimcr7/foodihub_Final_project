package com.example.finalproject.ui.home;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalproject.R;
import com.example.finalproject.adapter.CategoryAdapter;
import com.example.finalproject.adapter.RecipeAdapter;
import com.example.finalproject.data.RecipeRepository;
import com.example.finalproject.data.local.DBHelper;
import com.example.finalproject.data.local.FavoriteDao;
import com.example.finalproject.data.local.MyRecipeDao;
import com.example.finalproject.data.remote.FirebaseRepository;
import com.example.finalproject.data.remote.MealDbApi;
import com.example.finalproject.model.Category;
import com.example.finalproject.model.Recipe;
import com.example.finalproject.util.RecyclerItemClickListener;
import com.example.finalproject.util.SessionManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Home Fragment - Shows categories (horizontal) and recipes (grid) with search
 */
public class HomeFragment extends Fragment {

    // UI Components
    private EditText etSearch;
    private RecyclerView rvCategories, rvRecipes;
    private ProgressBar progressBar;
    private LinearLayout emptyState, errorState;
    private TextView tvEmptyTitle, tvEmptyMessage, tvErrorTitle, tvErrorMessage, tvCurrentCategory;
    private Button btnRetry, btnRetryError;

    // Adapters
    private CategoryAdapter categoryAdapter;
    private RecipeAdapter recipeAdapter;

    // Data
    private List<Category> categories = new ArrayList<>();
    private List<Recipe> recipes = new ArrayList<>();
    private String currentCategory = "Beef";

    // Repository
    private RecipeRepository recipeRepository;
    private MealDbApi mealDbApi;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        initAdapters();
        initRepository();
        setupListeners();
        loadData();
    }

    private void initViews(View view) {
        etSearch = view.findViewById(R.id.etSearch);
        rvCategories = view.findViewById(R.id.rvCategories);
        rvRecipes = view.findViewById(R.id.rvRecipes);
        progressBar = view.findViewById(R.id.progressBar);
        emptyState = view.findViewById(R.id.emptyState);
        errorState = view.findViewById(R.id.errorState);
        tvEmptyTitle = view.findViewById(R.id.tvEmptyTitle);
        tvEmptyMessage = view.findViewById(R.id.tvEmptyMessage);
        tvErrorTitle = view.findViewById(R.id.tvErrorTitle);
        tvErrorMessage = view.findViewById(R.id.tvErrorMessage);
        tvCurrentCategory = view.findViewById(R.id.tvCurrentCategory);
        btnRetry = view.findViewById(R.id.btnRetry);
        btnRetryError = view.findViewById(R.id.btnRetryError);
    }

    private void initAdapters() {
        // Categories - Horizontal
        categoryAdapter = new CategoryAdapter();
        rvCategories.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvCategories.setAdapter(categoryAdapter);

        // Recipes - Grid
        recipeAdapter = new RecipeAdapter();
        int spanCount = getResources().getBoolean(R.bool.is_tablet) ? 3 : 2;
        rvRecipes.setLayoutManager(new GridLayoutManager(requireContext(), spanCount));
        rvRecipes.setAdapter(recipeAdapter);
    }

    private void initRepository() {
        SessionManager sessionManager = new SessionManager(requireContext());
        DBHelper dbHelper = DBHelper.getInstance(requireContext());
        FavoriteDao favoriteDao = new FavoriteDao(dbHelper);
        MyRecipeDao myRecipeDao = new MyRecipeDao(dbHelper);
        MealDbApi mealDbApi = new MealDbApi(requireContext());
        FirebaseRepository firebaseRepository = new FirebaseRepository(sessionManager);
        recipeRepository = new RecipeRepository(favoriteDao, myRecipeDao, mealDbApi, firebaseRepository, sessionManager);
        this.mealDbApi = mealDbApi;
    }

    private void setupListeners() {
        // Search
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                return true;
            }
            return false;
        });

        // Category click
        categoryAdapter.setOnCategoryClickListener((category, position) -> {
            categoryAdapter.setSelectedPosition(position);
            currentCategory = category.getName();
            tvCurrentCategory.setText(currentCategory);
            loadRecipesForCategory(currentCategory);
        });

        // Recipe click
        recipeAdapter.setOnRecipeClickListener((recipe, position) -> {
            openRecipeDetail(recipe);
        });

        // Retry buttons
        btnRetry.setOnClickListener(v -> loadData());
        btnRetryError.setOnClickListener(v -> loadData());
    }

    private void loadData() {
        showLoading(true);
        hideStates();

        mealDbApi.fetchCategories(new MealDbApi.CategoriesCallback() {
            @Override
            public void onSuccess(List<Category> loadedCategories) {
                if (!isAdded()) return;
                categories.clear();
                categories.addAll(loadedCategories);
                categoryAdapter.setCategories(categories);

                // Set default category
                if (!categories.isEmpty()) {
                    currentCategory = categories.get(0).getName();
                    tvCurrentCategory.setText(currentCategory);
                    categoryAdapter.setSelectedPosition(0);
                    loadRecipesForCategory(currentCategory);
                } else {
                    showLoading(false);
                    showEmptyState();
                }
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                showLoading(false);
                showErrorState(error);
            }
        });
    }

    private void loadRecipesForCategory(String category) {
        showLoading(true);
        hideStates();

        mealDbApi.fetchMealsByCategory(category, new MealDbApi.MealsCallback() {
            @Override
            public void onSuccess(List<Recipe> loadedRecipes) {
                if (!isAdded()) return;
                recipes.clear();
                recipes.addAll(loadedRecipes);
                recipeAdapter.setRecipes(recipes);
                showLoading(false);

                if (recipes.isEmpty()) {
                    showEmptyState();
                } else {
                    showContent();
                }
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                showLoading(false);
                showErrorState(error);
            }
        });
    }

    private void performSearch() {
        String query = etSearch.getText().toString().trim();
        if (TextUtils.isEmpty(query)) {
            // Reload current category
            loadRecipesForCategory(currentCategory);
            return;
        }

        showLoading(true);
        hideStates();

        mealDbApi.searchMeals(query, new MealDbApi.MealsCallback() {
            @Override
            public void onSuccess(List<Recipe> loadedRecipes) {
                if (!isAdded()) return;
                recipes.clear();
                recipes.addAll(loadedRecipes);
                recipeAdapter.setRecipes(recipes);
                showLoading(false);

                tvCurrentCategory.setText("Search: " + query);
                categoryAdapter.setSelectedPosition(-1);

                if (recipes.isEmpty()) {
                    tvEmptyTitle.setText(R.string.no_recipes_found);
                    tvEmptyMessage.setText("No recipes found for \"" + query + "\"");
                    showEmptyState();
                } else {
                    showContent();
                }
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                showLoading(false);
                showErrorState(error);
            }
        });
    }

    private void openRecipeDetail(Recipe recipe) {
        android.content.Intent intent = new android.content.Intent(requireContext(), com.example.finalproject.ui.detail.RecipeDetailActivity.class);
        intent.putExtra("recipe_id", recipe.getId());
        intent.putExtra("is_user_created", recipe.isUserCreated());
        startActivity(intent);
    }

    // State Management
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        rvRecipes.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void hideStates() {
        emptyState.setVisibility(View.GONE);
        errorState.setVisibility(View.GONE);
    }

    private void showContent() {
        rvRecipes.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);
        errorState.setVisibility(View.GONE);
    }

    private void showEmptyState() {
        rvRecipes.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
        errorState.setVisibility(View.GONE);
    }

    private void showErrorState(String message) {
        rvRecipes.setVisibility(View.GONE);
        emptyState.setVisibility(View.GONE);
        errorState.setVisibility(View.VISIBLE);
        tvErrorMessage.setText(message);
    }
}