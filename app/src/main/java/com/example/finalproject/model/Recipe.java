package com.example.finalproject.model;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.ArrayList;
import java.util.List;

/**
 * Recipe model representing a meal from TheMealDB or a user-created recipe
 */
public class Recipe implements Parcelable {
    private String id;
    private String title;
    private String category;
    private String area;
    private String thumbnailUrl;
    private String instructions;
    private List<String> ingredients;
    private boolean isUserCreated;

    public Recipe() {
        // Empty constructor for Firebase
    }

    public Recipe(String id, String title, String category, String area, String thumbnailUrl,
                  String instructions, List<String> ingredients, boolean isUserCreated) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.area = area;
        this.thumbnailUrl = thumbnailUrl;
        this.instructions = instructions;
        this.ingredients = ingredients;
        this.isUserCreated = isUserCreated;
    }

    // Parcelable implementation
    protected Recipe(Parcel in) {
        id = in.readString();
        title = in.readString();
        category = in.readString();
        area = in.readString();
        thumbnailUrl = in.readString();
        instructions = in.readString();
        ingredients = in.createStringArrayList();
        isUserCreated = in.readByte() != 0;
    }

    public static final Creator<Recipe> CREATOR = new Creator<Recipe>() {
        @Override
        public Recipe createFromParcel(Parcel in) {
            return new Recipe(in);
        }

        @Override
        public Recipe[] newArray(int size) {
            return new Recipe[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(title);
        dest.writeString(category);
        dest.writeString(area);
        dest.writeString(thumbnailUrl);
        dest.writeString(instructions);
        dest.writeStringList(ingredients);
        dest.writeByte((byte) (isUserCreated ? 1 : 0));
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    public void setThumbnailUrl(String thumbnailUrl) {
        this.thumbnailUrl = thumbnailUrl;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public List<String> getIngredients() {
        return ingredients;
    }

    public void setIngredients(List<String> ingredients) {
        this.ingredients = ingredients;
    }

    public boolean isUserCreated() {
        return isUserCreated;
    }

    public void setUserCreated(boolean userCreated) {
        isUserCreated = userCreated;
    }
}