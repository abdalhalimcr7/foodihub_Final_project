package com.example.finalproject.data.local;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.finalproject.model.Recipe;
import com.example.finalproject.util.AppExecutors;

import java.util.ArrayList;
import java.util.List;

/**
 * DAO for favorites table - all operations run on background thread via DBHelper.runOnDbThread
 */
public class FavoriteDao {

    private final DBHelper dbHelper;

    public FavoriteDao(DBHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    // ==================== INSERT / UPDATE ====================

    public void insertFavorite(Recipe recipe, String ownerUid, DBHelper.DbCallback<Long> callback) {
        dbHelper.runOnDbThread(() -> {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(DBHelper.COL_FAV_RECIPE_ID, recipe.getId());
            values.put(DBHelper.COL_FAV_TITLE, recipe.getTitle());
            values.put(DBHelper.COL_FAV_CATEGORY, recipe.getCategory());
            values.put(DBHelper.COL_FAV_AREA, recipe.getArea());
            values.put(DBHelper.COL_FAV_THUMB, recipe.getThumbnailUrl());
            values.put(DBHelper.COL_FAV_INSTRUCTIONS, recipe.getInstructions());
            values.put(DBHelper.COL_FAV_INGREDIENTS, serializeIngredients(recipe.getIngredients()));
            values.put(DBHelper.COL_FAV_OWNER_UID, ownerUid);
            values.put(DBHelper.COL_FAV_UPDATED_AT, System.currentTimeMillis());

            // Use insertWithOnConflict to handle unique constraint (recipe_id + owner_uid)
            long result = db.insertWithOnConflict(
                    DBHelper.TABLE_FAVORITES,
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_REPLACE
            );
            return result;
        }, callback);
    }

    public void removeFavorite(String recipeId, String ownerUid, DBHelper.DbCallback<Integer> callback) {
        dbHelper.runOnDbThread(() -> {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            String where = DBHelper.COL_FAV_RECIPE_ID + " = ? AND " + DBHelper.COL_FAV_OWNER_UID + " = ?";
            String[] args = {recipeId, ownerUid};
            int rows = db.delete(DBHelper.TABLE_FAVORITES, where, args);
            return rows;
        }, callback);
    }

    // ==================== QUERY ====================

    public void getAllFavorites(String ownerUid, DBHelper.DbCallback<List<Recipe>> callback) {
        dbHelper.runOnDbThread(() -> {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            String[] columns = {
                    DBHelper.COL_FAV_LOCAL_ID,
                    DBHelper.COL_FAV_RECIPE_ID,
                    DBHelper.COL_FAV_TITLE,
                    DBHelper.COL_FAV_CATEGORY,
                    DBHelper.COL_FAV_AREA,
                    DBHelper.COL_FAV_THUMB,
                    DBHelper.COL_FAV_INSTRUCTIONS,
                    DBHelper.COL_FAV_INGREDIENTS,
                    DBHelper.COL_FAV_OWNER_UID,
                    DBHelper.COL_FAV_UPDATED_AT
            };
            String selection = DBHelper.COL_FAV_OWNER_UID + " = ?";
            String[] selectionArgs = {ownerUid};
            String orderBy = DBHelper.COL_FAV_UPDATED_AT + " DESC";

            Cursor cursor = db.query(
                    DBHelper.TABLE_FAVORITES,
                    columns,
                    selection,
                    selectionArgs,
                    null,
                    null,
                    orderBy
            );

            List<Recipe> favorites = new ArrayList<>();
            try {
                while (cursor.moveToNext()) {
                    favorites.add(cursorToRecipe(cursor));
                }
            } finally {
                cursor.close();
            }
            return favorites;
        }, callback);
    }

    public void isFavorite(String recipeId, String ownerUid, DBHelper.DbCallback<Boolean> callback) {
        dbHelper.runOnDbThread(() -> {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            String[] columns = {DBHelper.COL_FAV_LOCAL_ID};
            String selection = DBHelper.COL_FAV_RECIPE_ID + " = ? AND " + DBHelper.COL_FAV_OWNER_UID + " = ?";
            String[] selectionArgs = {recipeId, ownerUid};

            Cursor cursor = db.query(
                    DBHelper.TABLE_FAVORITES,
                    columns,
                    selection,
                    selectionArgs,
                    null,
                    null,
                    null
            );

            boolean exists = cursor.getCount() > 0;
            cursor.close();
            return exists;
        }, callback);
    }

    // ==================== SYNC SUPPORT ====================

    public void getFavoritesForSync(String ownerUid, DBHelper.DbCallback<List<Recipe>> callback) {
        // Same as getAllFavorites but could add filtering by updated_at in future
        getAllFavorites(ownerUid, callback);
    }

    public void upsertFromFirebase(Recipe recipe, String ownerUid, long updatedAt, DBHelper.DbCallback<Long> callback) {
        dbHelper.runOnDbThread(() -> {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(DBHelper.COL_FAV_RECIPE_ID, recipe.getId());
            values.put(DBHelper.COL_FAV_TITLE, recipe.getTitle());
            values.put(DBHelper.COL_FAV_CATEGORY, recipe.getCategory());
            values.put(DBHelper.COL_FAV_AREA, recipe.getArea());
            values.put(DBHelper.COL_FAV_THUMB, recipe.getThumbnailUrl());
            values.put(DBHelper.COL_FAV_INSTRUCTIONS, recipe.getInstructions());
            values.put(DBHelper.COL_FAV_INGREDIENTS, serializeIngredients(recipe.getIngredients()));
            values.put(DBHelper.COL_FAV_OWNER_UID, ownerUid);
            values.put(DBHelper.COL_FAV_UPDATED_AT, updatedAt);

            long result = db.insertWithOnConflict(
                    DBHelper.TABLE_FAVORITES,
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_REPLACE
            );
            return result;
        }, callback);
    }

    // ==================== HELPERS ====================

    private String serializeIngredients(List<String> ingredients) {
        if (ingredients == null || ingredients.isEmpty()) {
            return "[]";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < ingredients.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append('"').append(escapeJson(ingredients.get(i))).append('"');
        }
        sb.append("]");
        return sb.toString();
    }

    private List<String> deserializeIngredients(String json) {
        List<String> list = new ArrayList<>();
        if (json == null || json.equals("[]")) return list;

        // Simple JSON array parsing: ["item1","item2"]
        String trimmed = json.trim();
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            String content = trimmed.substring(1, trimmed.length() - 1);
            if (!content.isEmpty()) {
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

    private String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private String unescapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n").replace("\\r", "\r");
    }

    private Recipe cursorToRecipe(Cursor cursor) {
        Recipe recipe = new Recipe();
        recipe.setId(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.COL_FAV_RECIPE_ID)));
        recipe.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.COL_FAV_TITLE)));
        recipe.setCategory(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.COL_FAV_CATEGORY)));
        recipe.setArea(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.COL_FAV_AREA)));
        recipe.setThumbnailUrl(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.COL_FAV_THUMB)));
        recipe.setInstructions(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.COL_FAV_INSTRUCTIONS)));
        String ingredientsJson = cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.COL_FAV_INGREDIENTS));
        recipe.setIngredients(deserializeIngredients(ingredientsJson));
        recipe.setUserCreated(false); // Favorites from API are not user-created
        return recipe;
    }
}