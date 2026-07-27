package com.example.finalproject.ui.favorites;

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
import com.example.finalproject.adapter.FavoriteAdapter;
import com.example.finalproject.data.RecipeRepository;
import com.example.finalproject.data.local.DBHelper;
import com.example.finalproject.data.local.FavoriteDao;
import com.example.finalproject.data.local.MyRecipeDao;
import com.example.finalproject.data.remote.FirebaseRepository;
import com.example.finalproject.data.remote.MealDbApi;
import com.example.finalproject.model.Recipe;
import com.example.finalproject.util.RecyclerItemClickListener;
import com.example.finalproject.util.SessionManager;

import java.util.List;

/**
 * Favorites Fragment - Shows user's favorite recipes with swipe-to-delete
 */
public class FavoritesFragment extends Fragment {

    private RecyclerView rvFavorites;
    private ProgressBar progressBar;
    private LinearLayout emptyState;
    private TextView tvEmptyTitle, tvEmptyMessage;
    private Button btnRetry;

    private FavoriteAdapter adapter;
    private RecipeRepository recipeRepository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_favorites, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        initAdapter();
        initRepository();
        loadFavorites();
    }

    private void initViews(View view) {
        rvFavorites = view.findViewById(R.id.rvFavorites);
        progressBar = view.findViewById(R.id.progressBar);
        emptyState = view.findViewById(R.id.emptyState);
        tvEmptyTitle = view.findViewById(R.id.tvEmptyTitle);
        tvEmptyMessage = view.findViewById(R.id.tvEmptyMessage);
        btnRetry = view.findViewById(R.id.btnRetry);
    }

    private void initAdapter() {
        adapter = new FavoriteAdapter();
        rvFavorites.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvFavorites.setItemAnimator(new DefaultItemAnimator());
        rvFavorites.setAdapter(adapter);

        adapter.setOnFavoriteClickListener((recipe, position) -> {
            openRecipeDetail(recipe);
        });

        adapter.setOnFavoriteSwipeListener((recipe, position) -> {
            removeFavorite(recipe, position);
        });

        btnRetry.setOnClickListener(v -> loadFavorites());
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

    private void loadFavorites() {
        showLoading(true);
        recipeRepository.getFavorites(new RecipeRepository.RecipesCallback() {
            @Override
            public void onSuccess(List<Recipe> favorites) {
                if (!isAdded()) return;
                showLoading(false);
                adapter.setFavorites(favorites);
                if (favorites.isEmpty()) {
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

    private void removeFavorite(Recipe recipe, int position) {
        recipeRepository.toggleFavorite(recipe, new RecipeRepository.ActionCallback() {
            @Override
            public void onSuccess() {
                if (isAdded()) {
                    adapter.removeFavorite(position);
                    if (adapter.getItemCount() == 0) {
                        showEmptyState();
                    }
                    Toast.makeText(requireContext(), "Removed from favorites", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(String error) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Failed to remove: " + error, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void openRecipeDetail(Recipe recipe) {
        android.content.Intent intent = new android.content.Intent(requireContext(), com.example.finalproject.ui.detail.RecipeDetailActivity.class);
        intent.putExtra("recipe_id", recipe.getId());
        intent.putExtra("is_user_created", recipe.isUserCreated());
        startActivity(intent);
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        rvFavorites.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void showContent() {
        rvFavorites.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);
    }

    private void showEmptyState() {
        rvFavorites.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
    }

    private void showErrorState(String message) {
        rvFavorites.setVisibility(View.GONE);
        emptyState.setVisibility(View.VISIBLE);
        tvEmptyTitle.setText(R.string.error_loading);
        tvEmptyMessage.setText(message);
        btnRetry.setVisibility(View.VISIBLE);
    }
}