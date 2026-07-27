package com.example.finalproject.data.local;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.finalproject.model.Recipe;
import com.example.finalproject.util.AppExecutors;

import java.util.ArrayList;
import java.util.List;

/**
 * DAO for my_recipes table - user-created recipes with Firebase sync support
 */
public class MyRecipeDao {

    private final DBHelper dbHelper;

    public MyRecipeDao(DBHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    // ==================== INSERT / UPDATE ====================

    public void insertMyRecipe(Recipe recipe, String ownerUid, DBHelper.DbCallback<Long> callback) {
        dbHelper.runOnDbThread(() -> {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(DBHelper.COL_MY_OWNER_UID, ownerUid);
            values.put(DBHelper.COL_MY_TITLE, recipe.getTitle());
            values.put(DBHelper.COL_MY_CATEGORY, recipe.getCategory());
            values.put(DBHelper.COL_MY_INSTRUCTIONS, recipe.getInstructions());
            values.put(DBHelper.COL_MY_INGREDIENTS, serializeIngredients(recipe.getIngredients()));
            values.put(DBHelper.COL_MY_THUMB, recipe.getThumbnailUrl());
            long now = System.currentTimeMillis();
            values.put(DBHelper.COL_MY_CREATED_AT, now);
            values.put(DBHelper.COL_MY_UPDATED_AT, now);
            // remote_id is null initially, set after Firebase push

            long localId = db.insert(DBHelper.TABLE_MY_RECIPES, null, values);
            return localId;
        }, callback);
    }

    public void updateMyRecipe(Recipe recipe, DBHelper.DbCallback<Integer> callback) {
        dbHelper.runOnDbThread(() -> {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(DBHelper.COL_MY_TITLE, recipe.getTitle());
            values.put(DBHelper.COL_MY_CATEGORY, recipe.getCategory());
            values.put(DBHelper.COL_MY_INSTRUCTIONS, recipe.getInstructions());
            values.put(DBHelper.COL_MY_INGREDIENTS, serializeIngredients(recipe.getIngredients()));
            values.put(DBHelper.COL_MY_THUMB, recipe.getThumbnailUrl());
            values.put(DBHelper.COL_MY_UPDATED_AT, System.currentTimeMillis());

            String where = DBHelper.COL_MY_LOCAL_ID + " = ?";
            String[] args = {String.valueOf(recipe.getId())}; // Using local_id as id for user recipes

            int rows = db.update(DBHelper.TABLE_MY_RECIPES, values, where, args);
            return rows;
        }, callback);
    }

    public void deleteMyRecipe(long localId, DBHelper.DbCallback<Integer> callback) {
        dbHelper.runOnDbThread(() -> {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            String where = DBHelper.COL_MY_LOCAL_ID + " = ?";
            String[] args = {String.valueOf(localId)};
            int rows = db.delete(DBHelper.TABLE_MY_RECIPES, where, args);
            return rows;
        }, callback);
    }

    public void setRemoteId(long localId, String remoteId, DBHelper.DbCallback<Integer> callback) {
        dbHelper.runOnDbThread(() -> {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(DBHelper.COL_MY_REMOTE_ID, remoteId);
            values.put(DBHelper.COL_MY_UPDATED_AT, System.currentTimeMillis());

            String where = DBHelper.COL_MY_LOCAL_ID + " = ?";
            String[] args = {String.valueOf(localId)};
            int rows = db.update(DBHelper.TABLE_MY_RECIPES, values, where, args);
            return rows;
        }, callback);
    }

    // ==================== QUERY ====================

    public void getAllMyRecipes(String ownerUid, DBHelper.DbCallback<List<Recipe>> callback) {
        dbHelper.runOnDbThread(() -> {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            String[] columns = {
                    DBHelper.COL_MY_LOCAL_ID,
                    DBHelper.COL_MY_REMOTE_ID,
                    DBHelper.COL_MY_OWNER_UID,
                    DBHelper.COL_MY_TITLE,
                    DBHelper.COL_MY_CATEGORY,
                    DBHelper.COL_MY_INSTRUCTIONS,
                    DBHelper.COL_MY_INGREDIENTS,
                    DBHelper.COL_MY_THUMB,
                    DBHelper.COL_MY_CREATED_AT,
                    DBHelper.COL_MY_UPDATED_AT
            };
            String selection = DBHelper.COL_MY_OWNER_UID + " = ?";
            String[] selectionArgs = {ownerUid};
            String orderBy = DBHelper.COL_MY_UPDATED_AT + " DESC";

            Cursor cursor = db.query(
                    DBHelper.TABLE_MY_RECIPES,
                    columns,
                    selection,
                    selectionArgs,
                    null,
                    null,
                    orderBy
            );

            List<Recipe> recipes = new ArrayList<>();
            try {
                while (cursor.moveToNext()) {
                    recipes.add(cursorToRecipe(cursor));
                }
            } finally {
                cursor.close();
            }
            return recipes;
        }, callback);
    }

    public void getMyRecipeByLocalId(long localId, DBHelper.DbCallback<Recipe> callback) {
        dbHelper.runOnDbThread(() -> {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            String[] columns = {
                    DBHelper.COL_MY_LOCAL_ID,
                    DBHelper.COL_MY_REMOTE_ID,
                    DBHelper.COL_MY_OWNER_UID,
                    DBHelper.COL_MY_TITLE,
                    DBHelper.COL_MY_CATEGORY,
                    DBHelper.COL_MY_INSTRUCTIONS,
                    DBHelper.COL_MY_INGREDIENTS,
                    DBHelper.COL_MY_THUMB,
                    DBHelper.COL_MY_CREATED_AT,
                    DBHelper.COL_MY_UPDATED_AT
            };
            String selection = DBHelper.COL_MY_LOCAL_ID + " = ?";
            String[] selectionArgs = {String.valueOf(localId)};

            Cursor cursor = db.query(
                    DBHelper.TABLE_MY_RECIPES,
                    columns,
                    selection,
                    selectionArgs,
                    null,
                    null,
                    null
            );

            Recipe recipe = null;
            try {
                if (cursor.moveToFirst()) {
                    recipe = cursorToRecipe(cursor);
                }
            } finally {
                cursor.close();
            }
            return recipe;
        }, callback);
    }

    public void getMyRecipesForSync(String ownerUid, DBHelper.DbCallback<List<Recipe>> callback) {
        getAllMyRecipes(ownerUid, callback);
    }

    // ==================== SYNC SUPPORT ====================

    public void upsertFromFirebase(Recipe recipe, String ownerUid, String remoteId, long updatedAt, DBHelper.DbCallback<Long> callback) {
        dbHelper.runOnDbThread(() -> {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(DBHelper.COL_MY_REMOTE_ID, remoteId);
            values.put(DBHelper.COL_MY_OWNER_UID, ownerUid);
            values.put(DBHelper.COL_MY_TITLE, recipe.getTitle());
            values.put(DBHelper.COL_MY_CATEGORY, recipe.getCategory());
            values.put(DBHelper.COL_MY_INSTRUCTIONS, recipe.getInstructions());
            values.put(DBHelper.COL_MY_INGREDIENTS, serializeIngredients(recipe.getIngredients()));
            values.put(DBHelper.COL_MY_THUMB, recipe.getThumbnailUrl());
            values.put(DBHelper.COL_MY_UPDATED_AT, updatedAt);
            // created_at preserved if exists, else set to updatedAt
            values.put(DBHelper.COL_MY_CREATED_AT, updatedAt);

            // Try to find existing by remote_id
            String[] columns = {DBHelper.COL_MY_LOCAL_ID};
            String selection = DBHelper.COL_MY_REMOTE_ID + " = ? AND " + DBHelper.COL_MY_OWNER_UID + " = ?";
            String[] selectionArgs = {remoteId, ownerUid};
            Cursor cursor = db.query(DBHelper.TABLE_MY_RECIPES, columns, selection, selectionArgs, null, null, null);

            long result;
            try {
                if (cursor.moveToFirst()) {
                    long localId = cursor.getLong(0);
                    String where = DBHelper.COL_MY_LOCAL_ID + " = ?";
                    String[] args = {String.valueOf(localId)};
                    db.update(DBHelper.TABLE_MY_RECIPES, values, where, args);
                    result = localId;
                } else {
                    result = db.insert(DBHelper.TABLE_MY_RECIPES, null, values);
                }
            } finally {
                cursor.close();
            }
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
        // Use local_id as the id for user recipes
        recipe.setId(String.valueOf(cursor.getLong(cursor.getColumnIndexOrThrow(DBHelper.COL_MY_LOCAL_ID))));
        recipe.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.COL_MY_TITLE)));
        recipe.setCategory(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.COL_MY_CATEGORY)));
        recipe.setInstructions(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.COL_MY_INSTRUCTIONS)));
        String ingredientsJson = cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.COL_MY_INGREDIENTS));
        recipe.setIngredients(deserializeIngredients(ingredientsJson));
        recipe.setThumbnailUrl(cursor.getString(cursor.getColumnIndexOrThrow(DBHelper.COL_MY_THUMB)));
        recipe.setUserCreated(true);
        // Store remote_id in a way we can access it if needed
        // For now, we'll keep it simple - the DAO manages remote_id internally
        return recipe;
    }
}