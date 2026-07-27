package com.example.finalproject.ui.myrecipes;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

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

import java.util.ArrayList;
import java.util.List;

/**
 * Dialog Fragment for adding/editing personal recipes
 */
public class AddEditRecipeFragment extends DialogFragment {

    private static final String ARG_RECIPE = "recipe";

    // UI
    private EditText etTitle, etCategory, etImageUrl, etIngredients, etInstructions;
    private ImageView ivPreview;
    private Button btnSave, btnCancel;
    private ProgressBar progressBar;

    // Data
    private Recipe editingRecipe = null;
    private OnRecipeSavedListener listener;
    private RecipeRepository recipeRepository;

    public interface OnRecipeSavedListener {
        void onRecipeSaved();
    }

    public static AddEditRecipeFragment newInstance() {
        return new AddEditRecipeFragment();
    }

    public static AddEditRecipeFragment newInstance(Recipe recipe) {
        AddEditRecipeFragment fragment = new AddEditRecipeFragment();
        Bundle args = new Bundle();
        args.putParcelable(ARG_RECIPE, recipe);
        fragment.setArguments(args);
        return fragment;
    }

    public void setOnRecipeSavedListener(OnRecipeSavedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_add_edit_recipe, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        initRepository();
        loadRecipeIfEditing();
        setupListeners();
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void initViews(View view) {
        etTitle = view.findViewById(R.id.etTitle);
        etCategory = view.findViewById(R.id.etCategory);
        etImageUrl = view.findViewById(R.id.etImageUrl);
        etIngredients = view.findViewById(R.id.etIngredients);
        etInstructions = view.findViewById(R.id.etInstructions);
        ivPreview = view.findViewById(R.id.ivPreview);
        btnSave = view.findViewById(R.id.btnSave);
        btnCancel = view.findViewById(R.id.btnCancel);
        progressBar = view.findViewById(R.id.progressBar);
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

    private void loadRecipeIfEditing() {
        if (getArguments() != null) {
            editingRecipe = getArguments().getParcelable(ARG_RECIPE);
            if (editingRecipe != null) {
                etTitle.setText(editingRecipe.getTitle());
                etCategory.setText(editingRecipe.getCategory());
                etImageUrl.setText(editingRecipe.getThumbnailUrl());
                if (editingRecipe.getIngredients() != null) {
                    etIngredients.setText(TextUtils.join("\n", editingRecipe.getIngredients()));
                }
                etInstructions.setText(editingRecipe.getInstructions());
                loadPreviewImage(editingRecipe.getThumbnailUrl());
            }
        }
    }

    private void setupListeners() {
        btnCancel.setOnClickListener(v -> dismiss());

        btnSave.setOnClickListener(v -> {
            if (validateInput()) {
                saveRecipe();
            }
        });

        etImageUrl.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                String url = etImageUrl.getText().toString().trim();
                loadPreviewImage(url);
            }
        });
    }

    private boolean validateInput() {
        boolean valid = true;

        if (TextUtils.isEmpty(etTitle.getText())) {
            etTitle.setError("Title is required");
            valid = false;
        } else {
            etTitle.setError(null);
        }

        if (TextUtils.isEmpty(etIngredients.getText())) {
            etIngredients.setError("At least one ingredient is required");
            valid = false;
        } else {
            etIngredients.setError(null);
        }

        if (TextUtils.isEmpty(etInstructions.getText())) {
            etInstructions.setError("Instructions are required");
            valid = false;
        } else {
            etInstructions.setError(null);
        }

        return valid;
    }

    private void saveRecipe() {
        setLoading(true);

        String title = etTitle.getText().toString().trim();
        String category = etCategory.getText().toString().trim();
        String imageUrl = etImageUrl.getText().toString().trim();
        String ingredientsText = etIngredients.getText().toString().trim();
        String instructions = etInstructions.getText().toString().trim();

        List<String> ingredients = new ArrayList<>();
        for (String line : ingredientsText.split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                ingredients.add(trimmed);
            }
        }

        Recipe recipe = new Recipe();
        recipe.setTitle(title);
        recipe.setCategory(category);
        recipe.setThumbnailUrl(imageUrl);
        recipe.setIngredients(ingredients);
        recipe.setInstructions(instructions);
        recipe.setUserCreated(true);

        if (editingRecipe != null) {
            recipe.setId(editingRecipe.getId());
            recipeRepository.updateMyRecipe(recipe, new RecipeRepository.ActionCallback() {
                @Override
                public void onSuccess() {
                    if (isAdded()) {
                        setLoading(false);
                        Toast.makeText(requireContext(), "Recipe updated", Toast.LENGTH_SHORT).show();
                        if (listener != null) listener.onRecipeSaved();
                        dismiss();
                    }
                }

                @Override
                public void onError(String error) {
                    if (isAdded()) {
                        setLoading(false);
                        Toast.makeText(requireContext(), "Failed to update: " + error, Toast.LENGTH_LONG).show();
                    }
                }
            });
        } else {
            recipeRepository.addMyRecipe(recipe, new RecipeRepository.ActionCallback() {
                @Override
                public void onSuccess() {
                    if (isAdded()) {
                        setLoading(false);
                        Toast.makeText(requireContext(), "Recipe created", Toast.LENGTH_SHORT).show();
                        if (listener != null) listener.onRecipeSaved();
                        dismiss();
                    }
                }

                @Override
                public void onError(String error) {
                    if (isAdded()) {
                        setLoading(false);
                        Toast.makeText(requireContext(), "Failed to create: " + error, Toast.LENGTH_LONG).show();
                    }
                }
            });
        }
    }

    private void loadPreviewImage(String url) {
        if (!TextUtils.isEmpty(url)) {
            ivPreview.setVisibility(View.VISIBLE);
            Glide.with(this)
                    .load(url)
                    .apply(new RequestOptions()
                            .placeholder(R.drawable.ic_placeholder)
                            .error(R.drawable.ic_placeholder)
                            .centerCrop())
                    .into(ivPreview);
        } else {
            ivPreview.setVisibility(View.GONE);
        }
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!loading);
        btnCancel.setEnabled(!loading);
        btnSave.setText(loading ? "Saving..." : "Save");
    }
}