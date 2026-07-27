package com.example.finalproject.ui.myrecipes;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalproject.R;
import com.example.finalproject.adapter.RecipeAdapter;
import com.example.finalproject.data.RecipeRepository;
import com.example.finalproject.data.local.DBHelper;
import com.example.finalproject.data.local.FavoriteDao;
import com.example.finalproject.data.local.MyRecipeDao;
import com.example.finalproject.data.remote.FirebaseRepository;
import com.example.finalproject.data.remote.MealDbApi;
import com.example.finalproject.model.Recipe;
import com.example.finalproject.util.SessionManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/**
 * My Recipes Fragment - Shows user's personal recipes with FAB to add new
 */
public class MyRecipesFragment extends Fragment {

    private RecyclerView rvMyRecipes;
    private ProgressBar progressBar;
    private LinearLayout emptyState;
    private TextView tvEmptyTitle, tvEmptyMessage;
    private Button btnAddFirstRecipe;
    private FloatingActionButton fabAddRecipe;

    private RecipeAdapter adapter;
    private RecipeRepository recipeRepository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_my_recipes, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        initAdapter();
        initRepository();
        loadMyRecipes();
    }

    private void initViews(View view) {
        rvMyRecipes = view.findViewById(R.id.rvMyRecipes);
        progressBar = view.findViewById(R.id.progressBar);
        emptyState = view.findViewById(R.id.emptyState);
        tvEmptyTitle = view.findViewById(R.id.tvEmptyTitle);
        tvEmptyMessage = view.findViewById(R.id.tvEmptyMessage);
        btnAddFirstRecipe = view.findViewById(R.id.btnAddFirstRecipe);
        fabAddRecipe = view.findViewById(R.id.fabAddRecipe);

        fabAddRecipe.setOnClickListener(v -> openAddRecipe());
        btnAddFirstRecipe.setOnClickListener(v -> openAddRecipe());
    }

    private void initAdapter() {
        adapter = new RecipeAdapter();
        rvMyRecipes.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvMyRecipes.setItemAnimator(new DefaultItemAnimator());
        rvMyRecipes.setAdapter(adapter);

        adapter.setOnRecipeClickListener((recipe, position) -> {
            openRecipeDetail(recipe);
        });

        adapter.setOnFavoriteClickListener((recipe, position) -> {
            // For user recipes, favorite might not apply - could add to favorites
            toggleFavorite(recipe);
        });
    }

    private void initRepository() {
        SessionManager sessionManager = new SessionManager(requireContext());
        DBHelper dbHelper = DBHelper.getInstance(requireContext());
        FavoriteDao favoriteDao = new FavoriteDao(dbHelper);
        MyRecipeDao myRecipeDao = new MyRecipeDao(dbHelper);
        MealDbApi mealDbApi = new MealDbApi(requireContext());
        FirebaseRepository firebaseRepository = new FirebaseRepository(sessionManager);
        recipeRepository = new RecipeRepository(favoriteDao, myRecipeDao, mealDbApi, firebaseRepository, sessionManager);
    }

    private void loadMyRecipes() {
        showLoading(true);
        recipeRepository.getMyRecipes(new RecipeRepository.RecipesCallback() {
            @Override
            public void onSuccess(List<Recipe> recipes) {
                if (!isAdded()) return;
                showLoading(false);
                adapter.setRecipes(recipes);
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

    private void openAddRecipe() {
        AddEditRecipeFragment fragment = AddEditRecipeFragment.newInstance();
        fragment.setOnRecipeSavedListener(() -> loadMyRecipes());
        fragment.show(getParentFragmentManager(), "AddEditRecipeFragment");
    }

    private void openRecipeDetail(Recipe recipe) {
        android.content.Intent intent = new android.content.Intent(requireContext(), com.example.finalproject.ui.detail.RecipeDetailActivity.class);
        intent.putExtra("recipe_id", recipe.getId());
        intent.putExtra("is_user_created", true);
        startActivity(intent);
    }

    private void toggleFavorite(Recipe recipe) {
        // Could add user recipes to favorites
        recipeRepository.toggleFavorite(recipe, new RecipeRepository.ActionCallback() {
            @Override
            public void onSuccess() {
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Added to favorites", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(String error) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Failed: " + error, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        rvMyRecipes.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void showContent() {
        rvMyRecipes.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);
    }

    private void showEmptyState() {
        rvMyRecipes.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
    }

    private void showErrorState(String message) {
        rvMyRecipes.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
        tvEmptyTitle.setText(R.string.error_loading);
        tvEmptyMessage.setText(message);
    }
}