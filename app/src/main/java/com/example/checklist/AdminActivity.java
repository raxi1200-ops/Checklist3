package com.example.checklist;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AdminActivity extends AppCompatActivity {

    private TextView tvAdminTotalTasks;
    private TextView tvAdminCompletedTasks;
    private TextView tvAdminPendingTasks;
    private TextView tvAdminStreak;
    private TextView tvAdminEmptyTasks;

    private TaskAdapter taskAdapter;
    private final List<Task> taskList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        ImageView btnBack = findViewById(R.id.btnBack);
        tvAdminTotalTasks = findViewById(R.id.tvAdminTotalTasks);
        tvAdminCompletedTasks = findViewById(R.id.tvAdminCompletedTasks);
        tvAdminPendingTasks = findViewById(R.id.tvAdminPendingTasks);
        tvAdminStreak = findViewById(R.id.tvAdminStreak);
        tvAdminEmptyTasks = findViewById(R.id.tvAdminEmptyTasks);

        Button btnAdminCreateTask = findViewById(R.id.btnAdminCreateTask);
        Button btnAdminClearCompleted = findViewById(R.id.btnAdminClearCompleted);

        btnBack.setOnClickListener(v -> finish());

        btnAdminCreateTask.setOnClickListener(v ->
                TaskDialogHelper.showCreateTaskFlow(
                        this,
                        "[GLOBAL] ",
                        TaskStorage.getTodayFormatted(),
                        this::recargarMetricasYTareas
                )
        );

        btnAdminClearCompleted.setOnClickListener(v -> confirmarLimpiezaCompletadas());

        RecyclerView rvAdminTasks = findViewById(R.id.rvAdminTasks);
        rvAdminTasks.setLayoutManager(new LinearLayoutManager(this));
        taskAdapter = new TaskAdapter(taskList, new TaskAdapter.OnTaskActionListener() {
            @Override
            public void onTaskToggleCompleted(Task task, boolean isCompleted) {
                task.setCompleted(isCompleted);
                TaskStorage.updateTask(AdminActivity.this, task);
                recargarMetricasYTareas();
            }

            @Override
            public void onTaskEdit(Task task) {
                TaskDialogHelper.showEditTaskDialog(AdminActivity.this, task, AdminActivity.this::recargarMetricasYTareas);
            }

            @Override
            public void onTaskDelete(Task task) {
                TaskDialogHelper.showDeleteConfirmation(AdminActivity.this, task, AdminActivity.this::recargarMetricasYTareas);
            }
        });
        rvAdminTasks.setAdapter(taskAdapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        View mainView = findViewById(R.id.main);
        BackgroundHelper.applyBackground(this, mainView);
        recargarMetricasYTareas();
    }

    private void recargarMetricasYTareas() {
        TaskStorage.SystemMetrics metrics = TaskStorage.getSystemMetrics(this);

        tvAdminTotalTasks.setText(String.valueOf(metrics.totalTasks));
        tvAdminCompletedTasks.setText(String.format(Locale.getDefault(), "%d%% (%d)", metrics.completionPercentage, metrics.completedTasks));
        tvAdminPendingTasks.setText(String.valueOf(metrics.pendingTasks));
        tvAdminStreak.setText(String.format(Locale.getDefault(), "%d días", metrics.activeStreak));

        List<Task> loaded = TaskStorage.loadTasks(this);
        loaded.sort((a, b) -> {
            if (a.isCompleted() != b.isCompleted()) {
                return a.isCompleted() ? 1 : -1;
            }
            return Long.compare(b.getCreatedAt(), a.getCreatedAt());
        });

        taskList.clear();
        taskList.addAll(loaded);
        taskAdapter.notifyDataSetChanged();

        if (taskList.isEmpty()) {
            tvAdminEmptyTasks.setVisibility(View.VISIBLE);
        } else {
            tvAdminEmptyTasks.setVisibility(View.GONE);
        }
    }

    private void confirmarLimpiezaCompletadas() {
        new AlertDialog.Builder(this)
                .setTitle("🧹 Limpiar Tareas Completadas")
                .setMessage("¿Deseas eliminar únicamente las tareas que ya han sido marcadas como completadas?")
                .setPositiveButton("Limpiar", (dialog, which) -> {
                    TaskStorage.clearCompletedTasks(this);
                    recargarMetricasYTareas();
                    Toast.makeText(this, "Tareas completadas eliminadas", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
