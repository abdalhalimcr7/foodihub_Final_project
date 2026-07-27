package com.example.finalproject.data.remote;

import android.util.Log;

import com.example.finalproject.model.Recipe;
import com.example.finalproject.util.SessionManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Firebase Realtime Database operations for sync.
 * All methods are callback-based.
 */
public class FirebaseRepository {

    private static final String TAG = "FirebaseRepository";

    private final FirebaseDatabase database;
    private final SessionManager sessionManager;

    public FirebaseRepository(SessionManager sessionManager) {
        this.database = FirebaseDatabase.getInstance();
        this.sessionManager = sessionManager;
    }

    // ==================== Callbacks ====================

    public interface SyncCallback {
        void onSuccess();
        void onError(String error);
    }

    public interface DataCallback<T> {
        void onSuccess(T data);
        void onError(String error);
    }

    public interface OnProfileFetchListener {
        void onSuccess(String name);
        void onError(String error);
    }

    // ==================== User Profile ====================

    public void createUserProfile(String name, String email, SyncCallback callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError("Not logged in");
            return;
        }

        DatabaseReference userRef = database.getReference("users").child(uid);
        Map<String, Object> userData = new HashMap<>();
        userData.put("name", name);
        userData.put("email", email);
        userData.put("createdAt", System.currentTimeMillis());

        userRef.setValue(userData)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Create user profile failed", e);
                    callback.onError(e.getMessage());
                });
    }

    /**
     * Fetch user profile from RTDB to get the user's name.
     */
    public void fetchUserProfile(String uid, OnProfileFetchListener listener) {
        database.getReference("users").child(uid)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        String name = snapshot.child("name").getValue(String.class);
                        if (name == null || name.isEmpty()) {
                            name = snapshot.child("email").getValue(String.class);
                        }
                        if (name == null || name.isEmpty()) {
                            name = "User";
                        }
                        listener.onSuccess(name);
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        listener.onError(error.getMessage());
                    }
                });
    }

    // ==================== Favorites Sync ====================

    /**
     * Push a favorite to cloud: users/{uid}/favorites/{recipeId} = recipeData
     */
    public void pushFavorite(Recipe recipe, SyncCallback callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError("Not logged in");
            return;
        }

        DatabaseReference favRef = database.getReference("users").child(uid).child("favorites").child(recipe.getId());
        Map<String, Object> data = recipeToMap(recipe);
        data.put("updatedAt", System.currentTimeMillis());

        favRef.setValue(data)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Push favorite failed", e);
                    callback.onError(e.getMessage());
                });
    }

    /**
     * Remove favorite from cloud
     */
    public void removeFavorite(String recipeId, SyncCallback callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError("Not logged in");
            return;
        }

        DatabaseReference favRef = database.getReference("users").child(uid).child("favorites").child(recipeId);
        favRef.removeValue()
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Remove favorite failed", e);
                    callback.onError(e.getMessage());
                });
    }

    /**
     * Pull all favorites from cloud for current user
     */
    public void pullFavorites(DataCallback<List<SyncRecipe>> callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError("Not logged in");
            return;
        }

        DatabaseReference favRef = database.getReference("users").child(uid).child("favorites");
        favRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                List<SyncRecipe> recipes = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    SyncRecipe syncRecipe = parseSyncRecipe(child, false);
                    if (syncRecipe != null) {
                        recipes.add(syncRecipe);
                    }
                }
                callback.onSuccess(recipes);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Log.e(TAG, "Pull favorites cancelled", error.toException());
                callback.onError(error.getMessage());
            }
        });
    }

    // ==================== My Recipes Sync ====================

    /**
     * Push a new user recipe to cloud (uses push() to generate key)
     */
    public void pushMyRecipe(Recipe recipe, DataCallback<String> callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError("Not logged in");
            return;
        }

        DatabaseReference myRecipesRef = database.getReference("users").child(uid).child("my_recipes");
        DatabaseReference newRef = myRecipesRef.push();
        String remoteId = newRef.getKey();

        Map<String, Object> data = recipeToMap(recipe);
        data.put("updatedAt", System.currentTimeMillis());

        newRef.setValue(data)
                .addOnSuccessListener(aVoid -> callback.onSuccess(remoteId))
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Push my recipe failed", e);
                    callback.onError(e.getMessage());
                });
    }

    /**
     * Update existing user recipe in cloud (by remoteId)
     */
    public void updateMyRecipe(String remoteId, Recipe recipe, SyncCallback callback) {
        String uid = getCurrentUid();
        if (uid == null || remoteId == null) {
            callback.onError("Not logged in or missing remoteId");
            return;
        }

        DatabaseReference ref = database.getReference("users").child(uid).child("my_recipes").child(remoteId);
        Map<String, Object> data = recipeToMap(recipe);
        data.put("updatedAt", System.currentTimeMillis());

        ref.updateChildren(data)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Update my recipe failed", e);
                    callback.onError(e.getMessage());
                });
    }

    /**
     * Delete user recipe from cloud
     */
    public void deleteMyRecipe(String remoteId, SyncCallback callback) {
        String uid = getCurrentUid();
        if (uid == null || remoteId == null) {
            callback.onError("Not logged in or missing remoteId");
            return;
        }

        DatabaseReference ref = database.getReference("users").child(uid).child("my_recipes").child(remoteId);
        ref.removeValue()
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Delete my recipe failed", e);
                    callback.onError(e.getMessage());
                });
    }

    /**
     * Pull all user recipes from cloud
     */
    public void pullMyRecipes(DataCallback<List<SyncRecipe>> callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError("Not logged in");
            return;
        }

        DatabaseReference ref = database.getReference("users").child(uid).child("my_recipes");
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                List<SyncRecipe> recipes = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    SyncRecipe syncRecipe = parseSyncRecipe(child, true);
                    if (syncRecipe != null) {
                        syncRecipe.remoteId = child.getKey();
                        recipes.add(syncRecipe);
                    }
                }
                callback.onSuccess(recipes);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Log.e(TAG, "Pull my recipes cancelled", error.toException());
                callback.onError(error.getMessage());
            }
        });
    }

    // ==================== Helpers ====================

    private String getCurrentUid() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            return auth.getCurrentUser().getUid();
        }
        return sessionManager.getUid();
    }

    private Map<String, Object> recipeToMap(Recipe recipe) {
        Map<String, Object> map = new HashMap<>();
        map.put("title", recipe.getTitle());
        map.put("category", recipe.getCategory() != null ? recipe.getCategory() : "");
        map.put("area", recipe.getArea() != null ? recipe.getArea() : "");
        map.put("thumb", recipe.getThumbnailUrl() != null ? recipe.getThumbnailUrl() : "");
        map.put("instructions", recipe.getInstructions() != null ? recipe.getInstructions() : "");
        
        // Serialize ingredients list to JSON array string
        List<String> ingredients = recipe.getIngredients();
        if (ingredients != null && !ingredients.isEmpty()) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < ingredients.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append('"').append(escapeJson(ingredients.get(i))).append('"');
            }
            sb.append("]");
            map.put("ingredients", sb.toString());
        } else {
            map.put("ingredients", "[]");
        }
        return map;
    }

    private String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private SyncRecipe parseSyncRecipe(DataSnapshot snapshot, boolean isMyRecipe) {
        try {
            String title = snapshot.child("title").getValue(String.class);
            if (title == null) return null;

            String recipeId = snapshot.child("recipeId").getValue(String.class);
            if (recipeId == null && !isMyRecipe) {
                recipeId = snapshot.getKey(); // For favorites, key is recipeId
            }

            String category = snapshot.child("category").getValue(String.class);
            String area = snapshot.child("area").getValue(String.class);
            String thumb = snapshot.child("thumb").getValue(String.class);
            String instructions = snapshot.child("instructions").getValue(String.class);
            String ingredientsJson = snapshot.child("ingredients").getValue(String.class);
            Long updatedAt = snapshot.child("updatedAt").getValue(Long.class);

            SyncRecipe sync = new SyncRecipe();
            sync.recipeId = recipeId != null ? recipeId : "";
            sync.title = title;
            sync.category = category != null ? category : "";
            sync.area = area != null ? area : "";
            sync.thumb = thumb != null ? thumb : "";
            sync.instructions = instructions != null ? instructions : "";
            sync.ingredientsJson = ingredientsJson != null ? ingredientsJson : "[]";
            sync.updatedAt = updatedAt != null ? updatedAt : System.currentTimeMillis();
            sync.isUserCreated = isMyRecipe;

            return sync;
        } catch (Exception e) {
            Log.e(TAG, "Parse sync recipe failed", e);
            return null;
        }
    }

    // ==================== SyncRecipe Data Class ====================

    public static class SyncRecipe {
        public String recipeId;
        public String remoteId; // For my_recipes, the Firebase push key
        public String title;
        public String category;
        public String area;
        public String thumb;
        public String instructions;
        public String ingredientsJson;
        public long updatedAt;
        public boolean isUserCreated;

        public Recipe toRecipe(boolean isUserCreated) {
            Recipe recipe = new Recipe();
            recipe.setId(recipeId);
            recipe.setTitle(title);
            recipe.setCategory(category);
            recipe.setArea(area);
            recipe.setThumbnailUrl(thumb);
            recipe.setInstructions(instructions);
            recipe.setIngredients(parseIngredients(ingredientsJson));
            recipe.setUserCreated(isUserCreated);
            return recipe;
        }

        private List<String> parseIngredients(String json) {
            List<String> list = new ArrayList<>();
            if (json == null || json.equals("[]")) return list;
            
            String trimmed = json.trim();
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                String content = trimmed.substring(1, trimmed.length() - 1);
                if (!content.isEmpty()) {
                    // Simple split - handles basic JSON array
                    String[] items = content.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
                    for (String item : items) {
                        String cleaned = item.trim();
                        if (cleaned.startsWith("\"") && cleaned.endsWith("\"")) {
                            cleaned = cleaned.substring(1, cleaned.length() - 1);
                        }
                        list.add(unescapeJson(cleaned));
                    }
                }
            }
            return list;
        }

        private String unescapeJson(String input) {
            if (input == null) return "";
            return input.replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n").replace("\\r", "\r");
        }
    }
}