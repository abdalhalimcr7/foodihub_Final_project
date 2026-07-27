package com.example.finalproject.data.local;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.finalproject.util.AppExecutors;

/**
 * SQLiteOpenHelper for FoodieHub local database.
 * Tables: favorites, my_recipes
 */
public class DBHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "foodiehub.db";
    private static final int DATABASE_VERSION = 1;

    // Table names
    public static final String TABLE_FAVORITES = "favorites";
    public static final String TABLE_MY_RECIPES = "my_recipes";

    // Favorites columns
    public static final String COL_FAV_LOCAL_ID = "local_id";
    public static final String COL_FAV_RECIPE_ID = "recipe_id";
    public static final String COL_FAV_TITLE = "title";
    public static final String COL_FAV_CATEGORY = "category";
    public static final String COL_FAV_AREA = "area";
    public static final String COL_FAV_THUMB = "thumb";
    public static final String COL_FAV_INSTRUCTIONS = "instructions";
    public static final String COL_FAV_INGREDIENTS = "ingredients";
    public static final String COL_FAV_OWNER_UID = "owner_uid";
    public static final String COL_FAV_UPDATED_AT = "updated_at";

    // My Recipes columns
    public static final String COL_MY_LOCAL_ID = "local_id";
    public static final String COL_MY_REMOTE_ID = "remote_id";
    public static final String COL_MY_OWNER_UID = "owner_uid";
    public static final String COL_MY_TITLE = "title";
    public static final String COL_MY_CATEGORY = "category";
    public static final String COL_MY_INSTRUCTIONS = "instructions";
    public static final String COL_MY_INGREDIENTS = "ingredients";
    public static final String COL_MY_THUMB = "thumb";
    public static final String COL_MY_CREATED_AT = "created_at";
    public static final String COL_MY_UPDATED_AT = "updated_at";

    private static volatile DBHelper sInstance;

    public static DBHelper getInstance(Context context) {
        if (sInstance == null) {
            synchronized (DBHelper.class) {
                if (sInstance == null) {
                    sInstance = new DBHelper(context.getApplicationContext());
                }
            }
        }
        return sInstance;
    }

    private DBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Favorites table
        String createFavorites = "CREATE TABLE " + TABLE_FAVORITES + " (" +
                COL_FAV_LOCAL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_FAV_RECIPE_ID + " TEXT NOT NULL, " +
                COL_FAV_TITLE + " TEXT NOT NULL, " +
                COL_FAV_CATEGORY + " TEXT, " +
                COL_FAV_AREA + " TEXT, " +
                COL_FAV_THUMB + " TEXT, " +
                COL_FAV_INSTRUCTIONS + " TEXT, " +
                COL_FAV_INGREDIENTS + " TEXT, " +
                COL_FAV_OWNER_UID + " TEXT NOT NULL, " +
                COL_FAV_UPDATED_AT + " INTEGER NOT NULL, " +
                "UNIQUE(" + COL_FAV_RECIPE_ID + ", " + COL_FAV_OWNER_UID + ")" +
                ")";
        db.execSQL(createFavorites);

        // My Recipes table
        String createMyRecipes = "CREATE TABLE " + TABLE_MY_RECIPES + " (" +
                COL_MY_LOCAL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_MY_REMOTE_ID + " TEXT, " +
                COL_MY_OWNER_UID + " TEXT NOT NULL, " +
                COL_MY_TITLE + " TEXT NOT NULL, " +
                COL_MY_CATEGORY + " TEXT, " +
                COL_MY_INSTRUCTIONS + " TEXT, " +
                COL_MY_INGREDIENTS + " TEXT, " +
                COL_MY_THUMB + " TEXT, " +
                COL_MY_CREATED_AT + " INTEGER NOT NULL, " +
                COL_MY_UPDATED_AT + " INTEGER NOT NULL" +
                ")";
        db.execSQL(createMyRecipes);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_FAVORITES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_MY_RECIPES);
        onCreate(db);
    }

    /**
     * Helper to run a database operation on the background executor.
     * Caller must provide a callback to receive the result on the main thread.
     */
    public interface DbCallback<T> {
        void onResult(T result);
        void onError(Exception e);
    }

    public <T> void runOnDbThread(java.util.concurrent.Callable<T> callable, final DbCallback<T> callback) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                final T result = callable.call();
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> callback.onResult(result));
            } catch (Exception e) {
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> callback.onError(e));
            }
        });
    }
}