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
 * Adapter for Favorites list with swipe-to-delete support
 */
public class FavoriteAdapter extends RecyclerView.Adapter<FavoriteAdapter.FavoriteViewHolder> {

    private final List<Recipe> favorites = new ArrayList<>();
    private OnFavoriteClickListener clickListener;
    private OnFavoriteSwipeListener swipeListener;

    public interface OnFavoriteClickListener {
        void onFavoriteClick(Recipe recipe, int position);
    }

    public interface OnFavoriteSwipeListener {
        void onFavoriteSwiped(Recipe recipe, int position);
    }

    public void setOnFavoriteClickListener(OnFavoriteClickListener listener) {
        this.clickListener = listener;
    }

    public void setOnFavoriteSwipeListener(OnFavoriteSwipeListener listener) {
        this.swipeListener = listener;
    }

    public void setFavorites(List<Recipe> favorites) {
        this.favorites.clear();
        if (favorites != null) {
            this.favorites.addAll(favorites);
        }
        notifyDataSetChanged();
    }

    public void removeFavorite(int position) {
        if (position >= 0 && position < favorites.size()) {
            favorites.remove(position);
            notifyItemRemoved(position);
        }
    }

    public void addFavorite(Recipe recipe) {
        favorites.add(0, recipe);
        notifyItemInserted(0);
    }

    @NonNull
    @Override
    public FavoriteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_favorite, parent, false);
        return new FavoriteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FavoriteViewHolder holder, int position) {
        Recipe recipe = favorites.get(position);
        holder.bind(recipe);
    }

    @Override
    public int getItemCount() {
        return favorites.size();
    }

    class FavoriteViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivRecipeImage;
        private final TextView tvRecipeTitle;
        private final TextView tvRecipeCategory;
        private final ImageView ivDelete;

        FavoriteViewHolder(@NonNull View itemView) {
            super(itemView);
            ivRecipeImage = itemView.findViewById(R.id.ivRecipeImage);
            tvRecipeTitle = itemView.findViewById(R.id.tvRecipeTitle);
            tvRecipeCategory = itemView.findViewById(R.id.tvRecipeCategory);
            ivDelete = itemView.findViewById(R.id.ivDelete);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && clickListener != null) {
                    clickListener.onFavoriteClick(favorites.get(position), position);
                }
            });

            if (ivDelete != null) {
                ivDelete.setOnClickListener(v -> {
                    int position = getAdapterPosition();
                    if (position != RecyclerView.NO_POSITION && swipeListener != null) {
                        swipeListener.onFavoriteSwiped(favorites.get(position), position);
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

            Glide.with(itemView.getContext())
                    .load(recipe.getThumbnailUrl())
                    .apply(new RequestOptions()
                            .placeholder(R.drawable.ic_placeholder)
                            .error(R.drawable.ic_placeholder)
                            .centerCrop())
                    .into(ivRecipeImage);
        }
    }
}