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
import com.example.finalproject.model.Category;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for horizontal category list (HomeFragment)
 */
public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {

    private final List<Category> categories = new ArrayList<>();
    private OnCategoryClickListener listener;
    private int selectedPosition = 0;

    public interface OnCategoryClickListener {
        void onCategoryClick(Category category, int position);
    }

    public void setOnCategoryClickListener(OnCategoryClickListener listener) {
        this.listener = listener;
    }

    public void setCategories(List<Category> categories) {
        this.categories.clear();
        this.categories.addAll(categories);
        notifyDataSetChanged();
    }

    public void setSelectedPosition(int position) {
        int oldPosition = selectedPosition;
        selectedPosition = position;
        notifyItemChanged(oldPosition);
        notifyItemChanged(selectedPosition);
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        Category category = categories.get(position);
        holder.bind(category, position == selectedPosition);
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    class CategoryViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivCategoryImage;
        private final TextView tvCategoryName;
        private final View selectionIndicator;

        CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCategoryImage = itemView.findViewById(R.id.ivCategoryImage);
            tvCategoryName = itemView.findViewById(R.id.tvCategoryName);
            selectionIndicator = itemView.findViewById(R.id.selectionIndicator);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onCategoryClick(categories.get(position), position);
                }
            });
        }

        void bind(Category category, boolean isSelected) {
            tvCategoryName.setText(category.getName());

            // Load category image with Glide
            Glide.with(itemView.getContext())
                    .load(category.getThumbnailUrl())
                    .apply(new RequestOptions()
                            .placeholder(R.drawable.ic_placeholder)
                            .error(R.drawable.ic_placeholder)
                            .centerCrop())
                    .into(ivCategoryImage);

            // Visual feedback for selection
            if (isSelected) {
                selectionIndicator.setVisibility(View.VISIBLE);
                tvCategoryName.setTextColor(itemView.getContext().getColor(R.color.primary));
                tvCategoryName.setTypeface(null, android.graphics.Typeface.BOLD);
            } else {
                selectionIndicator.setVisibility(View.INVISIBLE);
                tvCategoryName.setTextColor(itemView.getContext().getColor(R.color.text_secondary));
                tvCategoryName.setTypeface(null, android.graphics.Typeface.NORMAL);
            }
        }
    }
}