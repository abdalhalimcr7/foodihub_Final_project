package com.example.finalproject.model;

/**
 * Category model representing a meal category from TheMealDB
 */
public class Category {
    private String id;
    private String name;
    private String thumbnailUrl;
    private String description;

    public Category() {
        // Empty constructor for Firebase
    }

    public Category(String id, String name, String thumbnailUrl, String description) {
        this.id = id;
        this.name = name;
        this.thumbnailUrl = thumbnailUrl;
        this.description = description;
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    public void setThumbnailUrl(String thumbnailUrl) {
        this.thumbnailUrl = thumbnailUrl;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}