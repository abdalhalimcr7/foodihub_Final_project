package com.example.finalproject.data;

import android.util.Log;

import com.example.finalproject.data.local.DBHelper;
import com.example.finalproject.data.local.FavoriteDao;
import com.example.finalproject.data.local.MyRecipeDao;
import com.example.finalproject.data.remote.FirebaseRepository;
import com.example.finalproject.data.remote.MealDbApi;
import com.example.finalproject.model.Category;
import com.example.finalproject.model.Recipe;
import com.example.finalproject.util.SessionManager;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Central repository - orchestrates local DB, MealDbApi, and FirebaseRepository.
 * UI (Fragments/Activities) should ONLY talk to this class.
 */
public class RecipeRepository {

    private static final String TAG = "RecipeRepository";

    private final FavoriteDao favoriteDao;
    private final MyRecipeDao myRecipeDao;
    private final MealDbApi mealDbApi;
    private final FirebaseRepository firebaseRepository;
    private final SessionManager sessionManager;

    // Sync state for syncFromFirebase
    private SyncCompleteCallback syncCallback;
    private int syncPendingCount;
    private String syncError;

    // Sync state for mergeFavorites
    private ActionCallback mergeFavoritesCallback;
    private int mergeFavoritesPendingCount;
    private String mergeFavoritesError;

    private String currentCategory = "Beef"; // default category

    public RecipeRepository(FavoriteDao favoriteDao, MyRecipeDao myRecipeDao,
                            MealDbApi mealDbApi, FirebaseRepository firebaseRepository,
                            SessionManager sessionManager) {
        this.favoriteDao = favoriteDao;
        this.myRecipeDao = myRecipeDao;
        this.mealDbApi = mealDbApi;
        this.firebaseRepository = firebaseRepository;
        this.sessionManager = sessionManager;
    }

    // ==================== Callbacks ====================

    public interface CategoriesCallback {
        void onSuccess(List<Category> categories);
        void onError(String error);
    }

    public interface RecipesCallback {
        void onSuccess(List<Recipe> recipes);
        void onError(String error);
    }

    public interface RecipeCallback {
        void onSuccess(Recipe recipe);
        void onError(String error);
    }

    public interface ActionCallback {
        void onSuccess();
        void onError(String error);
    }

    public interface BooleanCallback {
        void onResult(boolean result);
    }

    public interface SyncCompleteCallback {
        void onComplete();
        void onError(String error);
    }

    // ==================== Categories ====================

    public void fetchCategories(CategoriesCallback callback) {
        mealDbApi.fetchCategories(new MealDbApi.CategoriesCallback() {
            @Override
            public void onSuccess(List<Category> categories) {
                callback.onSuccess(categories);
            }
            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    // ==================== Recipes (Home) ====================

    public void setCurrentCategory(String category) {
        this.currentCategory = category;
    }

    public String getCurrentCategory() {
        return currentCategory;
    }

    public void fetchRecipesForCategory(String category, RecipesCallback callback) {
        mealDbApi.fetchMealsByCategory(category, new MealDbApi.MealsCallback() {
            @Override
            public void onSuccess(List<Recipe> meals) {
                callback.onSuccess(meals);
            }
            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    public void searchRecipes(String query, RecipesCallback callback) {
        mealDbApi.searchMeals(query, new MealDbApi.MealsCallback() {
            @Override
            public void onSuccess(List<Recipe> meals) {
                callback.onSuccess(meals);
            }
            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    public void fetchRecipeDetail(String recipeId, RecipeCallback callback) {
        mealDbApi.fetchMealDetail(recipeId, new MealDbApi.MealDetailCallback() {
            @Override
            public void onSuccess(Recipe recipe) {
                callback.onSuccess(recipe);
            }
            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }

    // ==================== Favorites ====================

    public void getFavorites(RecipesCallback callback) {
        String uid = sessionManager.getUid();
        if (uid == null) {
            callback.onError("Not logged in");
            return;
        }
        favoriteDao.getAllFavorites(uid, new DBHelper.DbCallback<List<Recipe>>() {
            @Override
            public void onResult(List<Recipe> result) {
                callback.onSuccess(result);
            }
            @Override
            public void onError(Exception e) {
                callback.onError(e.getMessage());
            }
        });
    }

    public void isFavorite(String recipeId, BooleanCallback callback) {
        String uid = sessionManager.getUid();
        if (uid == null) {
            callback.onResult(false);
            return;
        }
        favoriteDao.isFavorite(recipeId, uid, new DBHelper.DbCallback<Boolean>() {
            @Override
            public void onResult(Boolean result) {
                callback.onResult(result != null && result);
            }
            @Override
            public void onError(Exception e) {
                callback.onResult(false);
            }
        });
    }

    public void toggleFavorite(Recipe recipe, ActionCallback callback) {
        String uid = sessionManager.getUid();
        if (uid == null) {
            callback.onError("Not logged in");
            return;
        }

        favoriteDao.isFavorite(recipe.getId(), uid, new DBHelper.DbCallback<Boolean>() {
            @Override
            public void onResult(Boolean isFav) {
                if (Boolean.TRUE.equals(isFav)) {
                    // Remove favorite
                    favoriteDao.removeFavorite(recipe.getId(), uid, new DBHelper.DbCallback<Integer>() {
                        @Override
                        public void onResult(Integer rows) {
                            if (rows > 0) {
                                // Also remove from Firebase (async, fire-and-forget)
                                firebaseRepository.removeFavorite(recipe.getId(), new FirebaseRepository.SyncCallback() {
                                    @Override
                                    public void onSuccess() { /* ok */ }
                                    @Override
                                    public void onError(String error) { Log.w(TAG, "Firebase remove fav failed: " + error); }
                                });
                                callback.onSuccess();
                            } else {
                                callback.onError("Failed to remove favorite");
                            }
                        }
                        @Override
                        public void onError(Exception e) {
                            callback.onError("Failed to remove favorite: " + e.getMessage());
                        }
                    });
                } else {
                    // Add favorite
                    favoriteDao.insertFavorite(recipe, uid, new DBHelper.DbCallback<Long>() {
                        @Override
                        public void onResult(Long result) {
                            if (result > 0) {
                                // Also push to Firebase (async, fire-and-forget)
                                firebaseRepository.pushFavorite(recipe, new FirebaseRepository.SyncCallback() {
                                    @Override
                                    public void onSuccess() { /* ok */ }
                                    @Override
                                    public void onError(String error) { Log.w(TAG, "Firebase push fav failed: " + error); }
                                });
                                callback.onSuccess();
                            } else {
                                callback.onError("Failed to add favorite");
                            }
                        }
                        @Override
                        public void onError(Exception e) {
                            callback.onError("Failed to add favorite: " + e.getMessage());
                        }
                    });
                }
            }
            @Override
            public void onError(Exception e) {
                callback.onError("Failed to check favorite status: " + e.getMessage());
            }
        });
    }

    // ==================== My Recipes ====================

    public void getMyRecipes(RecipesCallback callback) {
        String uid = sessionManager.getUid();
        if (uid == null) {
            callback.onError("Not logged in");
            return;
        }
        myRecipeDao.getAllMyRecipes(uid, new DBHelper.DbCallback<List<Recipe>>() {
            @Override
            public void onResult(List<Recipe> result) {
                callback.onSuccess(result);
            }
            @Override
            public void onError(Exception e) {
                callback.onError(e.getMessage());
            }
        });
    }

    public void getMyRecipeById(long localId, RecipeCallback callback) {
        myRecipeDao.getMyRecipeByLocalId(localId, new DBHelper.DbCallback<Recipe>() {
            @Override
            public void onResult(Recipe result) {
                if (result != null) {
                    callback.onSuccess(result);
                } else {
                    callback.onError("Recipe not found");
                }
            }
            @Override
            public void onError(Exception e) {
                callback.onError(e.getMessage());
            }
        });
    }

    public void addMyRecipe(Recipe recipe, ActionCallback callback) {
        String uid = sessionManager.getUid();
        if (uid == null) {
            callback.onError("Not logged in");
            return;
        }
        myRecipeDao.insertMyRecipe(recipe, uid, new DBHelper.DbCallback<Long>() {
            @Override
            public void onResult(Long localId) {
                if (localId > 0) {
                    // Push to Firebase to get remoteId
                    firebaseRepository.pushMyRecipe(recipe, new FirebaseRepository.DataCallback<String>() {
                        @Override
                        public void onSuccess(String remoteId) {
                            myRecipeDao.setRemoteId(localId, remoteId, new DBHelper.DbCallback<Integer>() {
                                @Override
                                public void onResult(Integer rows) {
                                    if (rows > 0) callback.onSuccess();
                                    else callback.onError("Failed to save remote ID");
                                }
                                @Override
                                public void onError(Exception e) {
                                    callback.onError("Failed to save remote ID: " + e.getMessage());
                                }
                            });
                        }
                        @Override
                        public void onError(String error) {
                            // Local save succeeded, Firebase failed - that's ok for offline
                            Log.w(TAG, "Firebase push my recipe failed (offline ok): " + error);
                            callback.onSuccess();
                        }
                    });
                } else {
                    callback.onError("Failed to save recipe locally");
                }
            }
            @Override
            public void onError(Exception e) {
                callback.onError("Failed to save recipe locally: " + e.getMessage());
            }
        });
    }

    public void updateMyRecipe(Recipe recipe, ActionCallback callback) {
        myRecipeDao.updateMyRecipe(recipe, new DBHelper.DbCallback<Integer>() {
            @Override
            public void onResult(Integer rows) {
                if (rows > 0) {
                    // Update Firebase if we have remoteId
                    // For simplicity, we'd need to track remoteId - skipping for now
                    callback.onSuccess();
                } else {
                    callback.onError("Failed to update recipe");
                }
            }
            @Override
            public void onError(Exception e) {
                callback.onError("Failed to update recipe: " + e.getMessage());
            }
        });
    }

    public void deleteMyRecipe(long localId, ActionCallback callback) {
        // TODO: Also delete from Firebase if we have remoteId
        myRecipeDao.deleteMyRecipe(localId, new DBHelper.DbCallback<Integer>() {
            @Override
            public void onResult(Integer rows) {
                if (rows > 0) callback.onSuccess();
                else callback.onError("Failed to delete recipe");
            }
            @Override
            public void onError(Exception e) {
                callback.onError("Failed to delete recipe: " + e.getMessage());
            }
        });
    }

    // ==================== Firebase Sync (called on login) ====================

    public void syncFromFirebase(SyncCompleteCallback callback) {
        String uid = sessionManager.getUid();
        if (uid == null) {
            callback.onError("Not logged in");
            return;
        }

        // Initialize sync state
        this.syncCallback = callback;
        this.syncPendingCount = 2;
        this.syncError = null;

        // Sync Favorites
        firebaseRepository.pullFavorites(new FirebaseRepository.DataCallback<List<FirebaseRepository.SyncRecipe>>() {
            @Override
            public void onSuccess(List<FirebaseRepository.SyncRecipe> cloudRecipes) {
                mergeFavorites(cloudRecipes, new ActionCallback() {
                    @Override
                    public void onSuccess() {
                        onSyncTaskComplete();
                    }
                    @Override
                    public void onError(String e) {
                        syncError = e;
                        onSyncTaskComplete();
                    }
                });
            }
            @Override
            public void onError(String e) {
                syncError = e;
                onSyncTaskComplete();
            }
        });

        // Sync My Recipes
        firebaseRepository.pullMyRecipes(new FirebaseRepository.DataCallback<List<FirebaseRepository.SyncRecipe>>() {
            @Override
            public void onSuccess(List<FirebaseRepository.SyncRecipe> cloudRecipes) {
                mergeMyRecipes(cloudRecipes, new ActionCallback() {
                    @Override
                    public void onSuccess() {
                        onSyncTaskComplete();
                    }
                    @Override
                    public void onError(String e) {
                        syncError = e;
                        onSyncTaskComplete();
                    }
                });
            }
            @Override
            public void onError(String e) {
                syncError = e;
                onSyncTaskComplete();
            }
        });
    }

    private void onSyncTaskComplete() {
        syncPendingCount--;
        if (syncPendingCount == 0) {
            SyncCompleteCallback callback = syncCallback;
            String error = syncError;
            syncCallback = null; // Clear callback reference
            if (callback != null) {
                if (error != null) {
                    callback.onError(error);
                } else {
                    callback.onComplete();
                }
            }
        }
    }

    private void mergeFavorites(List<FirebaseRepository.SyncRecipe> cloudRecipes, ActionCallback callback) {
        String uid = sessionManager.getUid();
        if (uid == null) {
            callback.onError("No uid");
            return;
        }

        // Initialize merge state
        this.mergeFavoritesCallback = callback;
        this.mergeFavoritesPendingCount = cloudRecipes.size();
        this.mergeFavoritesError = null;

        if (cloudRecipes.isEmpty()) {
            callback.onSuccess();
            return;
        }

        favoriteDao.getAllFavorites(uid, new DBHelper.DbCallback<List<Recipe>>() {
            @Override
            public void onResult(List<Recipe> localRecipes) {
                // Build map of local by recipeId
                Map<String, Recipe> localMap = new HashMap<>();
                for (Recipe r : localRecipes) {
                    localMap.put(r.getId(), r);
                }

                for (FirebaseRepository.SyncRecipe cloud : cloudRecipes) {
                    Recipe local = localMap.get(cloud.recipeId);
                    if (local == null) {
                        // New from cloud - insert
                        Recipe r = cloud.toRecipe(false);
                        favoriteDao.upsertFromFirebase(r, uid, cloud.updatedAt, new DBHelper.DbCallback<Long>() {
                            @Override
                            public void onResult(Long result) {
                                onMergeFavoriteComplete();
                            }
                            @Override
                            public void onError(Exception e) {
                                mergeFavoritesError = e.getMessage();
                                onMergeFavoriteComplete();
                            }
                        });
                    } else {
                        // Exists locally - last-write-wins
                        long localUpdated = getLocalFavoriteUpdatedAt(local.getId(), uid);
                        if (cloud.updatedAt > localUpdated) {
                            // Cloud is newer - update local
                            Recipe r = cloud.toRecipe(false);
                            favoriteDao.upsertFromFirebase(r, uid, cloud.updatedAt, new DBHelper.DbCallback<Long>() {
                                @Override
                                public void onResult(Long result) {
                                    onMergeFavoriteComplete();
                                }
                                @Override
                                public void onError(Exception e) {
                                    mergeFavoritesError = e.getMessage();
                                    onMergeFavoriteComplete();
                                }
                            });
                        } else {
                            // Local is newer or equal - push local to cloud
                            firebaseRepository.pushFavorite(local, new FirebaseRepository.SyncCallback() {
                                @Override
                                public void onSuccess() { onMergeFavoriteComplete(); }
                                @Override
                                public void onError(String e) { onMergeFavoriteComplete(); }
                            });
                        }
                    }
                }
            }
            @Override
            public void onError(Exception e) {
                callback.onError(e.getMessage());
            }
        });
    }

    private void onMergeFavoriteComplete() {
        mergeFavoritesPendingCount--;
        if (mergeFavoritesPendingCount == 0) {
            ActionCallback callback = mergeFavoritesCallback;
            String error = mergeFavoritesError;
            mergeFavoritesCallback = null;
            if (callback != null) {
                if (error != null) callback.onError(error);
                else callback.onSuccess();
            }
        }
    }

    private long getLocalFavoriteUpdatedAt(String recipeId, String uid) {
        // This would need a DAO method - for now return 0 to force cloud win
        // TODO: Add getFavoriteUpdatedAt to FavoriteDao
        return 0;
    }

    private void mergeMyRecipes(List<FirebaseRepository.SyncRecipe> cloudRecipes, ActionCallback callback) {
        String uid = sessionManager.getUid();
        if (uid == null) {
            callback.onError("No uid");
            return;
        }

        myRecipeDao.getAllMyRecipes(uid, new DBHelper.DbCallback<List<Recipe>>() {
            @Override
            public void onResult(List<Recipe> localRecipes) {
                int[] pending = {cloudRecipes.size()};
                String[] error = {null};

                if (cloudRecipes.isEmpty()) {
                    callback.onSuccess();
                    return;
                }

                for (FirebaseRepository.SyncRecipe cloud : cloudRecipes) {
                    Recipe r = cloud.toRecipe(true);
                    myRecipeDao.upsertFromFirebase(r, uid, cloud.remoteId, cloud.updatedAt, new DBHelper.DbCallback<Long>() {
                        @Override
                        public void onResult(Long result) {
                            checkMergeMyRecipesDone(pending, error, callback);
                        }
                        @Override
                        public void onError(Exception e) {
                            error[0] = e.getMessage();
                            checkMergeMyRecipesDone(pending, error, callback);
                        }
                    });
                }
            }
            @Override
            public void onError(Exception e) {
                callback.onError(e.getMessage());
            }
        });
    }

    private void checkMergeMyRecipesDone(int[] pending, String[] error, ActionCallback callback) {
        pending[0]--;
        if (pending[0] == 0) {
            if (error[0] != null) callback.onError(error[0]);
            else callback.onSuccess();
        }
    }
}