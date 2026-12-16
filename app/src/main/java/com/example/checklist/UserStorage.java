package com.example.checklist;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class UserStorage {

    private static final String PREFS_NAME = "checklist_user_prefs";
    private static final String KEY_USERS_JSON = "users_json";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_CURRENT_USERNAME = "current_username";
    private static final String KEY_CURRENT_NAME = "current_name";
    private static final String KEY_CURRENT_ROLE = "current_role";

    public static class User {
        public final String name;
        public final String username;
        public final String password;
        public final String roleMode;

        public User(String name, String username, String password, String roleMode) {
            this.name = name != null ? name.trim() : "";
            this.username = username != null ? username.trim().toLowerCase() : "";
            this.password = password != null ? password : "";
            this.roleMode = TaskStorage.ROLE_ADMIN.equalsIgnoreCase(roleMode)
                    ? TaskStorage.ROLE_ADMIN : TaskStorage.ROLE_USER;
        }
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static List<User> loadUsers(Context context) {
        initDefaultUsers(context);
        List<User> users = new ArrayList<>();
        String jsonStr = getPrefs(context).getString(KEY_USERS_JSON, "[]");
        try {
            JSONArray array = new JSONArray(jsonStr);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                User u = new User(
                        obj.optString("name", ""),
                        obj.optString("username", ""),
                        obj.optString("password", ""),
                        obj.optString("roleMode", TaskStorage.ROLE_USER)
                );
                users.add(u);
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return users;
    }

    public static void saveUsers(Context context, List<User> users) {
        JSONArray array = new JSONArray();
        for (User u : users) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("name", u.name);
                obj.put("username", u.username);
                obj.put("password", u.password);
                obj.put("roleMode", u.roleMode);
                array.put(obj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        getPrefs(context).edit().putString(KEY_USERS_JSON, array.toString()).apply();
    }

    public static void initDefaultUsers(Context context) {
        SharedPreferences prefs = getPrefs(context);
        if (!prefs.contains(KEY_USERS_JSON)) {
            List<User> defaults = new ArrayList<>();
            defaults.add(new User("Administrador", "admin", "admin123", TaskStorage.ROLE_ADMIN));
            defaults.add(new User("Usuario", "usuario", "user123", TaskStorage.ROLE_USER));
            saveUsers(context, defaults);
        }
    }

    public static boolean registerUser(Context context, String name, String username, String password, String roleMode) {
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            return false;
        }

        String cleanUsername = username.trim().toLowerCase();
        List<User> users = loadUsers(context);
        for (User u : users) {
            if (u.username.equalsIgnoreCase(cleanUsername)) {
                return false; // El usuario ya existe
            }
        }

        User newUser = new User(name, cleanUsername, password, roleMode);
        users.add(newUser);
        saveUsers(context, users);

        // Iniciar sesión automáticamente tras registrarse
        loginUserSession(context, newUser);
        return true;
    }

    public static boolean loginUser(Context context, String usernameOrEmail, String password) {
        if (usernameOrEmail == null || password == null) return false;

        String cleanUsername = usernameOrEmail.trim().toLowerCase();
        List<User> users = loadUsers(context);
        for (User u : users) {
            if (u.username.equalsIgnoreCase(cleanUsername) && u.password.equals(password)) {
                loginUserSession(context, u);
                return true;
            }
        }
        return false;
    }

    private static void loginUserSession(Context context, User user) {
        getPrefs(context).edit()
                .putBoolean(KEY_IS_LOGGED_IN, true)
                .putString(KEY_CURRENT_USERNAME, user.username)
                .putString(KEY_CURRENT_NAME, user.name)
                .putString(KEY_CURRENT_ROLE, user.roleMode)
                .apply();

        // Sincronizar nombre y rol en TaskStorage
        TaskStorage.setUserName(context, user.name.isEmpty() ? user.username : user.name);
        TaskStorage.setUserRoleMode(context, user.roleMode);
    }

    public static boolean isLoggedIn(Context context) {
        return getPrefs(context).getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public static User getCurrentUser(Context context) {
        if (!isLoggedIn(context)) return null;
        SharedPreferences prefs = getPrefs(context);
        return new User(
                prefs.getString(KEY_CURRENT_NAME, "Usuario"),
                prefs.getString(KEY_CURRENT_USERNAME, "usuario"),
                "",
                prefs.getString(KEY_CURRENT_ROLE, TaskStorage.ROLE_USER)
        );
    }

    public static void logoutUser(Context context) {
        getPrefs(context).edit()
                .putBoolean(KEY_IS_LOGGED_IN, false)
                .remove(KEY_CURRENT_USERNAME)
                .remove(KEY_CURRENT_NAME)
                .remove(KEY_CURRENT_ROLE)
                .apply();

        // Restablecer rol a USER por defecto
        TaskStorage.setUserRoleMode(context, TaskStorage.ROLE_USER);
    }
}
