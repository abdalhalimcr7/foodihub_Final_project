package com.example.finalproject.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.example.finalproject.R;
import com.example.finalproject.model.Recipe;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for recipe grid (HomeFragment, FavoritesFragment, MyRecipesFragment)
 */
public class RecipeAdapter extends RecyclerView.Adapter<RecipeAdapter.RecipeViewHolder> {

    private final List<Recipe> recipes = new ArrayList<>();
    private OnRecipeClickListener listener;
    private boolean showFavoriteButton = false;
    private OnFavoriteClickListener favoriteListener;

    public interface OnRecipeClickListener {
        void onRecipeClick(Recipe recipe, int position);
    }

    public interface OnFavoriteClickListener {
        void onFavoriteClick(Recipe recipe, int position);
    }

    public void setOnRecipeClickListener(OnRecipeClickListener listener) {
        this.listener = listener;
    }

    public void setOnFavoriteClickListener(OnFavoriteClickListener listener) {
        this.favoriteListener = listener;
        this.showFavoriteButton = true;
    }

    public void setRecipes(List<Recipe> recipes) {
        this.recipes.clear();
        if (recipes != null) {
            this.recipes.addAll(recipes);
        }
        notifyDataSetChanged();
    }

    public void addRecipe(Recipe recipe) {
        recipes.add(recipe);
        notifyItemInserted(recipes.size() - 1);
    }

    public void removeRecipe(int position) {
        if (position >= 0 && position < recipes.size()) {
            recipes.remove(position);
            notifyItemRemoved(position);
        }
    }

    public void updateRecipe(int position, Recipe recipe) {
        if (position >= 0 && position < recipes.size()) {
            recipes.set(position, recipe);
            notifyItemChanged(position);
        }
    }

    @NonNull
    @Override
    public RecipeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recipe, parent, false);
        return new RecipeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecipeViewHolder holder, int position) {
        Recipe recipe = recipes.get(position);
        holder.bind(recipe);
    }

    @Override
    public int getItemCount() {
        return recipes.size();
    }

    class RecipeViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivRecipeImage;
        private final TextView tvRecipeTitle;
        private final TextView tvRecipeCategory;
        private final ImageView ivFavorite;

        RecipeViewHolder(@NonNull View itemView) {
            super(itemView);
            ivRecipeImage = itemView.findViewById(R.id.ivRecipeImage);
            tvRecipeTitle = itemView.findViewById(R.id.tvRecipeTitle);
            tvRecipeCategory = itemView.findViewById(R.id.tvRecipeCategory);
            ivFavorite = itemView.findViewById(R.id.ivFavorite);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onRecipeClick(recipes.get(position), position);
                }
            });

            if (ivFavorite != null) {
                ivFavorite.setOnClickListener(v -> {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION && favoriteListener != null) {
                        favoriteListener.onFavoriteClick(recipes.get(position), position);
                    }
                });
            }
        }

        void bind(Recipe recipe) {
            tvRecipeTitle.setText(recipe.getTitle());
            
            String category = recipe.getCategory();
            if (category != null && !category.isEmpty()) {
                tvRecipeCategory.setText(category);
                tvRecipeCategory.setVisibility(View.VISIBLE);
            } else {
                tvRecipeCategory.setVisibility(View.GONE);
            }

            // Load recipe image with Glide
            Glide.with(itemView.getContext())
                    .load(recipe.getThumbnailUrl())
                    .apply(new RequestOptions()
                            .placeholder(R.drawable.ic_placeholder)
                            .error(R.drawable.ic_placeholder)
                            .centerCrop())
                    .into(ivRecipeImage);

            // Show/hide favorite button
            if (ivFavorite != null) {
                ivFavorite.setVisibility(showFavoriteButton ? View.VISIBLE : View.GONE);
                // Set favorite icon state based on whether it's a favorite
                // For now, just show the icon - actual state would come from repository
            }
        }
    }
}