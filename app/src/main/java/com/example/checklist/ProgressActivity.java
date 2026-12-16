package com.example.checklist;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.List;
import java.util.Locale;

public class ProgressActivity extends AppCompatActivity {

    private TextView tvCompletedCount;
    private TextView tvPendingCount;
    private TextView tvStreakMessage;
    private TextView tvStreakGoal;
    private TextView tvProductivityMessage;
    private TextView tvAiInsightText;
    private ProgressBar pbStreak;
    private ProgressBar pbProductivity;
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_progress);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
                return insets;
            });
        }

        tvCompletedCount = findViewById(R.id.tvCompletedCount);
        tvPendingCount = findViewById(R.id.tvPendingCount);
        tvStreakMessage = findViewById(R.id.tvStreakMessage);
        tvStreakGoal = findViewById(R.id.tvStreakGoal);
        tvProductivityMessage = findViewById(R.id.tvProductivityMessage);
        tvAiInsightText = findViewById(R.id.tvAiInsightText);
        pbStreak = findViewById(R.id.pbStreak);
        pbProductivity = findViewById(R.id.pbProductivity);

        bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_progreso);

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_objetivos) {
                startActivity(new Intent(ProgressActivity.this, MainActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (itemId == R.id.nav_calendario) {
                startActivity(new Intent(ProgressActivity.this, CalendarActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (itemId == R.id.nav_progreso) {
                return true;
            } else if (itemId == R.id.nav_perfil) {
                startActivity(new Intent(ProgressActivity.this, ProfileActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            }
            return false;
        });

        actualizarEstadisticas();
    }

    @Override
    protected void onResume() {
        super.onResume();
        View mainView = findViewById(R.id.main);
        BackgroundHelper.applyBackground(this, mainView);

        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_progreso);
        }
        actualizarEstadisticas();
    }

    private void actualizarEstadisticas() {
        List<Task> tasks = TaskStorage.loadTasks(this);
        int completed = 0;
        int pending = 0;
        for (Task t : tasks) {
            if (t.isCompleted()) {
                completed++;
            } else {
                pending++;
            }
        }

        tvCompletedCount.setText(String.valueOf(completed));
        tvPendingCount.setText(String.valueOf(pending));

        // Racha y días activos en los últimos 7 días
        int streakDays = TaskStorage.calculateStreakDays(this);
        int activeLast7Days = TaskStorage.countCompletedLast7Days(this);

        if (streakDays == 0) {
            tvStreakMessage.setText("Completa una tarea hoy para iniciar tu racha.");
        } else if (streakDays == 1) {
            tvStreakMessage.setText("¡Llevas 1 día consecutivo cumpliendo tareas!");
        } else {
            tvStreakMessage.setText(String.format(
                    Locale.getDefault(),
                    "¡Llevas %d días seguidos cumpliendo tus metas!",
                    streakDays
            ));
        }

        pbStreak.setMax(7);
        pbStreak.setProgress(Math.min(7, activeLast7Days));
        tvStreakGoal.setText(String.format(
                Locale.getDefault(),
                "%d/7 días activos en la última semana",
                activeLast7Days
        ));

        // Productividad general + meta diaria
        int total = completed + pending;
        int productivityPct = (total == 0) ? 0 : Math.round((completed * 100f) / total);
        pbProductivity.setProgress(productivityPct);

        int dailyGoal = TaskStorage.getDailyGoal(this);
        int completedToday = 0;
        for (Task t : TaskStorage.getTasksByDate(this, TaskStorage.getTodayFormatted())) {
            if (t.isCompleted()) completedToday++;
        }

        if (total == 0) {
            tvProductivityMessage.setText("Aún no tienes tareas registradas. Crea una en la pantalla Principal.");
        } else {
            String nivel;
            if (productivityPct >= 80) nivel = "excelente";
            else if (productivityPct >= 50) nivel = "muy bueno";
            else if (productivityPct > 0) nivel = "en progreso";
            else nivel = "inicial";

            tvProductivityMessage.setText(String.format(
                    Locale.getDefault(),
                    "Tu rendimiento general es %s (%d%%). Hoy completaste %d de tu meta diaria de %d tareas.",
                    nivel,
                    productivityPct,
                    completedToday,
                    dailyGoal
            ));
        }

        // Análisis personalizado de IA local
        tvAiInsightText.setText(AiAssistant.generateProductivityInsight(this));
    }
}
