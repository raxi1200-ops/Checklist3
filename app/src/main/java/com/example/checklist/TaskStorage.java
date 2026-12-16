package com.example.checklist;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class TaskStorage {

    private static final String PREFS_NAME = "checklist_prefs";
    private static final String KEY_TASKS = "tasks_json";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_ROLE = "user_role";
    private static final String KEY_DAILY_GOAL = "daily_goal";
    private static final String KEY_AI_HANDLED_DATE = "ai_handled_date";
    private static final String KEY_USER_AVATAR_URI = "user_avatar_uri";
    private static final String KEY_APP_BACKGROUND_URI = "app_background_uri";
    private static final String KEY_USER_ROLE_MODE = "user_role_mode";

    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";

    private static final Locale LOCALE_ES = Locale.forLanguageTag("es-ES");

    public static String getTodayFormatted() {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
    }

    public static String getTodayHeaderFormatted() {
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE, d MMMM", LOCALE_ES);
        String formatted = sdf.format(new Date());
        if (formatted.isEmpty()) return formatted;
        return formatted.substring(0, 1).toUpperCase(LOCALE_ES) + formatted.substring(1);
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static List<Task> loadTasks(Context context) {
        List<Task> tasks = new ArrayList<>();
        String jsonStr = getPrefs(context).getString(KEY_TASKS, "[]");
        try {
            JSONArray array = new JSONArray(jsonStr);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                Task task = new Task(
                        obj.optString("id", ""),
                        obj.optString("title", ""),
                        obj.optString("description", ""),
                        obj.optInt("priorityColor", 0xFF10B981),
                        obj.optString("date", getTodayFormatted()),
                        obj.optString("time", ""),
                        obj.optBoolean("completed", false),
                        obj.optLong("createdAt", System.currentTimeMillis()),
                        obj.optString("photoUri", "")
                );
                tasks.add(task);
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return tasks;
    }

    public static void saveTasks(Context context, List<Task> tasks) {
        JSONArray array = new JSONArray();
        for (Task task : tasks) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", task.getId());
                obj.put("title", task.getTitle());
                obj.put("description", task.getDescription());
                obj.put("priorityColor", task.getPriorityColor());
                obj.put("date", task.getDate());
                obj.put("time", task.getTime());
                obj.put("completed", task.isCompleted());
                obj.put("createdAt", task.getCreatedAt());
                obj.put("photoUri", task.getPhotoUri());
                array.put(obj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        getPrefs(context).edit().putString(KEY_TASKS, array.toString()).apply();
    }

    public static void addTask(Context context, Task task) {
        List<Task> tasks = loadTasks(context);
        tasks.add(task);
        saveTasks(context, tasks);
    }

    public static void updateTask(Context context, Task updatedTask) {
        List<Task> tasks = loadTasks(context);
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId().equals(updatedTask.getId())) {
                tasks.set(i, updatedTask);
                break;
            }
        }
        saveTasks(context, tasks);
    }

    public static void deleteTask(Context context, String taskId) {
        List<Task> tasks = loadTasks(context);
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId().equals(taskId)) {
                tasks.remove(i);
                break;
            }
        }
        saveTasks(context, tasks);
    }

    public static List<Task> getTasksByDate(Context context, String date) {
        List<Task> all = loadTasks(context);
        List<Task> filtered = new ArrayList<>();
        for (Task t : all) {
            if (date.equals(t.getDate())) {
                filtered.add(t);
            }
        }
        return filtered;
    }

    public static int calculateStreakDays(Context context) {
        List<Task> all = loadTasks(context);
        Set<String> completedDates = new HashSet<>();
        for (Task t : all) {
            if (t.isCompleted() && t.getDate() != null) {
                completedDates.add(t.getDate());
            }
        }
        if (completedDates.isEmpty()) return 0;

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        String today = sdf.format(cal.getTime());

        if (!completedDates.contains(today)) {
            cal.add(Calendar.DAY_OF_YEAR, -1);
            String yesterday = sdf.format(cal.getTime());
            if (!completedDates.contains(yesterday)) {
                return 0;
            }
        }

        int streak = 0;
        while (completedDates.contains(sdf.format(cal.getTime()))) {
            streak++;
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        return streak;
    }

    public static int countCompletedLast7Days(Context context) {
        List<Task> all = loadTasks(context);
        Set<String> completedDates = new HashSet<>();
        for (Task t : all) {
            if (t.isCompleted() && t.getDate() != null) {
                completedDates.add(t.getDate());
            }
        }

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        int activeDays = 0;
        for (int i = 0; i < 7; i++) {
            if (completedDates.contains(sdf.format(cal.getTime()))) {
                activeDays++;
            }
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        return activeDays;
    }

    public static boolean isValidDate(String date) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        sdf.setLenient(false);
        try {
            sdf.parse(date);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    // Perfil de usuario
    public static String getUserName(Context context) {
        return getPrefs(context).getString(KEY_USER_NAME, "Usuario");
    }

    public static void setUserName(Context context, String name) {
        String clean = (name == null || name.trim().isEmpty()) ? "Usuario" : name.trim();
        getPrefs(context).edit().putString(KEY_USER_NAME, clean).apply();
    }

    public static String getUserRole(Context context) {
        return getPrefs(context).getString(KEY_USER_ROLE, "Organizando mis metas diarias");
    }

    public static void setUserRole(Context context, String role) {
        String clean = (role == null || role.trim().isEmpty()) ? "Organizando mis metas diarias" : role.trim();
        getPrefs(context).edit().putString(KEY_USER_ROLE, clean).apply();
    }

    public static int getDailyGoal(Context context) {
        return getPrefs(context).getInt(KEY_DAILY_GOAL, 5);
    }

    public static void setDailyGoal(Context context, int goal) {
        int clamped = Math.max(1, Math.min(50, goal));
        getPrefs(context).edit().putInt(KEY_DAILY_GOAL, clamped).apply();
    }

    public static String getUserAvatarUri(Context context) {
        return getPrefs(context).getString(KEY_USER_AVATAR_URI, "");
    }

    public static void setUserAvatarUri(Context context, String uriString) {
        getPrefs(context).edit().putString(KEY_USER_AVATAR_URI, uriString != null ? uriString : "").apply();
    }

    public static String getAppBackgroundUri(Context context) {
        return getPrefs(context).getString(KEY_APP_BACKGROUND_URI, "");
    }

    public static void setAppBackgroundUri(Context context, String uriString) {
        getPrefs(context).edit().putString(KEY_APP_BACKGROUND_URI, uriString != null ? uriString : "").apply();
    }

    public static boolean isAiSuggestionHandledToday(Context context) {
        String handledDate = getPrefs(context).getString(KEY_AI_HANDLED_DATE, "");
        return getTodayFormatted().equals(handledDate);
    }

    public static void markAiSuggestionHandledToday(Context context) {
        getPrefs(context).edit().putString(KEY_AI_HANDLED_DATE, getTodayFormatted()).apply();
    }

    public static void clearAllTasks(Context context) {
        getPrefs(context).edit().remove(KEY_TASKS).remove(KEY_AI_HANDLED_DATE).apply();
    }

    // Modos de Rol (USER / ADMIN)
    public static String getUserRoleMode(Context context) {
        return getPrefs(context).getString(KEY_USER_ROLE_MODE, ROLE_USER);
    }

    public static void setUserRoleMode(Context context, String mode) {
        String cleanMode = ROLE_ADMIN.equalsIgnoreCase(mode) ? ROLE_ADMIN : ROLE_USER;
        getPrefs(context).edit().putString(KEY_USER_ROLE_MODE, cleanMode).apply();
    }

    public static boolean isAdmin(Context context) {
        return ROLE_ADMIN.equals(getUserRoleMode(context));
    }

    public static void clearCompletedTasks(Context context) {
        List<Task> tasks = loadTasks(context);
        List<Task> pendingOnly = new ArrayList<>();
        for (Task t : tasks) {
            if (!t.isCompleted()) {
                pendingOnly.add(t);
            }
        }
        saveTasks(context, pendingOnly);
    }

    public static class SystemMetrics {
        public final int totalTasks;
        public final int completedTasks;
        public final int pendingTasks;
        public final int completionPercentage;
        public final int activeStreak;

        public SystemMetrics(int totalTasks, int completedTasks, int pendingTasks, int completionPercentage, int activeStreak) {
            this.totalTasks = totalTasks;
            this.completedTasks = completedTasks;
            this.pendingTasks = pendingTasks;
            this.completionPercentage = completionPercentage;
            this.activeStreak = activeStreak;
        }
    }

    public static SystemMetrics getSystemMetrics(Context context) {
        List<Task> tasks = loadTasks(context);
        int total = tasks.size();
        int completed = 0;
        for (Task t : tasks) {
            if (t.isCompleted()) completed++;
        }
        int pending = total - completed;
        int percentage = total > 0 ? (completed * 100) / total : 0;
        int streak = calculateStreakDays(context);

        return new SystemMetrics(total, completed, pending, percentage, streak);
    }
}
