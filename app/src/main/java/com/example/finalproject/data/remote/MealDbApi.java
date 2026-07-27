package com.example.finalproject.data.remote;

import android.content.Context;

import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.example.finalproject.model.Category;
import com.example.finalproject.model.Recipe;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * TheMealDB API client using Volley.
 * All methods are callback-based for async operation.
 */
public class MealDbApi {

    private static final String BASE_URL = "https://www.themealdb.com/api/json/v1/1/";

    private final VolleySingleton volleySingleton;

    public MealDbApi(Context context) {
        this.volleySingleton = VolleySingleton.getInstance(context);
    }

    // ==================== Callbacks ====================

    public interface CategoriesCallback {
        void onSuccess(List<Category> categories);
        void onError(String error);
    }

    public interface MealsCallback {
        void onSuccess(List<Recipe> meals);
        void onError(String error);
    }

    public interface MealDetailCallback {
        void onSuccess(Recipe recipe);
        void onError(String error);
    }

    // ==================== API Methods ====================

    /**
     * Fetch all categories: GET categories.php
     */
    public void fetchCategories(final CategoriesCallback callback) {
        String url = BASE_URL + "categories.php";

        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    List<Category> categories = new ArrayList<>();
                    try {
                        JSONArray categoriesArray = response.getJSONArray("categories");
                        for (int i = 0; i < categoriesArray.length(); i++) {
                            JSONObject catObj = categoriesArray.getJSONObject(i);
                            String id = catObj.getString("idCategory");
                            String name = catObj.getString("strCategory");
                            String thumb = catObj.getString("strCategoryThumb");
                            String desc = catObj.getString("strCategoryDescription");
                            categories.add(new Category(id, name, thumb, desc));
                        }
                        callback.onSuccess(categories);
                    } catch (JSONException e) {
                        callback.onError("JSON parse error: " + e.getMessage());
                    }
                },
                error -> callback.onError(networkErrorToString(error))
        );

        volleySingleton.addToRequestQueue(request);
    }

    /**
     * Fetch meals by category: GET filter.php?c={category}
     */
    public void fetchMealsByCategory(String category, final MealsCallback callback) {
        String url = BASE_URL + "filter.php?c=" + category;

        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    List<Recipe> meals = new ArrayList<>();
                    try {
                        JSONArray mealsArray = response.getJSONArray("meals");
                        if (mealsArray != null) {
                            for (int i = 0; i < mealsArray.length(); i++) {
                                JSONObject mealObj = mealsArray.getJSONObject(i);
                                Recipe recipe = parseMealSummary(mealObj);
                                if (recipe != null) {
                                    meals.add(recipe);
                                }
                            }
                        }
                        callback.onSuccess(meals);
                    } catch (JSONException e) {
                        callback.onError("JSON parse error: " + e.getMessage());
                    }
                },
                error -> callback.onError(networkErrorToString(error))
        );

        volleySingleton.addToRequestQueue(request);
    }

    /**
     * Search meals by name: GET search.php?s={query}
     */
    public void searchMeals(String query, final MealsCallback callback) {
        String url = BASE_URL + "search.php?s=" + query;

        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    List<Recipe> meals = new ArrayList<>();
                    try {
                        JSONArray mealsArray = response.getJSONArray("meals");
                        if (mealsArray != null) {
                            for (int i = 0; i < mealsArray.length(); i++) {
                                JSONObject mealObj = mealsArray.getJSONObject(i);
                                Recipe recipe = parseMealSummary(mealObj);
                                if (recipe != null) {
                                    meals.add(recipe);
                                }
                            }
                        }
                        callback.onSuccess(meals);
                    } catch (JSONException e) {
                        // search.php returns null "meals" when no results
                        callback.onSuccess(meals); // empty list is valid
                    }
                },
                error -> callback.onError(networkErrorToString(error))
        );

        volleySingleton.addToRequestQueue(request);
    }

    /**
     * Fetch full meal detail by ID: GET lookup.php?i={id}
     */
    public void fetchMealDetail(String mealId, final MealDetailCallback callback) {
        String url = BASE_URL + "lookup.php?i=" + mealId;

        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        JSONArray mealsArray = response.getJSONArray("meals");
                        if (mealsArray != null && mealsArray.length() > 0) {
                            JSONObject mealObj = mealsArray.getJSONObject(0);
                            Recipe recipe = parseFullMeal(mealObj);
                            callback.onSuccess(recipe);
                        } else {
                            callback.onError("Meal not found");
                        }
                    } catch (JSONException e) {
                        callback.onError("JSON parse error: " + e.getMessage());
                    }
                },
                error -> callback.onError(networkErrorToString(error))
        );

        volleySingleton.addToRequestQueue(request);
    }

    // ==================== JSON Parsing Helpers ====================

    /**
     * Parse minimal meal data from filter.php or search.php (id, name, thumbnail only)
     */
    private Recipe parseMealSummary(JSONObject obj) {
        try {
            String id = obj.getString("idMeal");
            String title = obj.getString("strMeal");
            String thumb = obj.getString("strMealThumb");
            // Category and area are empty in filter.php results
            return new Recipe(id, title, "", "", thumb, "", null, false);
        } catch (JSONException e) {
            return null;
        }
    }

    /**
     * Parse full meal data from lookup.php including ingredients, instructions, category, area
     */
    private Recipe parseFullMeal(JSONObject obj) throws JSONException {
        String id = obj.getString("idMeal");
        String title = obj.getString("strMeal");
        String category = obj.optString("strCategory", "");
        String area = obj.optString("strArea", "");
        String thumb = obj.getString("strMealThumb");
        String instructions = obj.optString("strInstructions", "");

        // Parse ingredients (strIngredient1..20, strMeasure1..20)
        List<String> ingredients = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            String ingredient = obj.optString("strIngredient" + i, "").trim();
            String measure = obj.optString("strMeasure" + i, "").trim();
            if (!ingredient.isEmpty()) {
                String combined = measure.isEmpty() ? ingredient : measure + " " + ingredient;
                ingredients.add(combined);
            }
        }

        return new Recipe(id, title, category, area, thumb, instructions, ingredients, false);
    }

    // ==================== Error Helpers ====================

    private String networkErrorToString(VolleyError error) {
        if (error.networkResponse != null) {
            return "Server error: " + error.networkResponse.statusCode;
        } else if (error.getClass().getSimpleName().equals("TimeoutError")) {
            return "Connection timeout";
        } else if (error.getClass().getSimpleName().equals("NoConnectionError")) {
            return "No internet connection";
        } else {
            return "Network error: " + error.getMessage();
        }
    }
}