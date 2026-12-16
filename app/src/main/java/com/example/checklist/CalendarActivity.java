package com.example.checklist;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CalendarView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CalendarActivity extends AppCompatActivity {

    private CalendarView calendarView;
    private TextView tvSelectedDate;
    private TextView tvListHeader;
    private TextView tvEmptyCalendar;
    private RecyclerView rvCalendarTasks;
    private BottomNavigationView bottomNav;

    private final List<Task> filteredTasks = new ArrayList<>();
    private TaskAdapter taskAdapter;
    private String currentSelectedDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activitycalendar);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
                return insets;
            });
        }

        // 1. Inicializar componentes
        calendarView = findViewById(R.id.calendarView);
        tvSelectedDate = findViewById(R.id.tvSelectedDate);
        tvListHeader = findViewById(R.id.tvListHeader);
        tvEmptyCalendar = findViewById(R.id.tvEmptyCalendar);
        rvCalendarTasks = findViewById(R.id.rvCalendarTasks);
        bottomNav = findViewById(R.id.bottom_navigation);
        FloatingActionButton fabAddCalendarTask = findViewById(R.id.fabAddCalendarTask);

        // 2. Configurar RecyclerView con TaskAdapter
        rvCalendarTasks.setLayoutManager(new LinearLayoutManager(this));
        taskAdapter = new TaskAdapter(filteredTasks, new TaskAdapter.OnTaskActionListener() {
            @Override
            public void onTaskToggleCompleted(Task task, boolean isCompleted) {
                task.setCompleted(isCompleted);
                TaskStorage.updateTask(CalendarActivity.this, task);
                filtrarActividadesPorFecha(currentSelectedDate);
            }

            @Override
            public void onTaskEdit(Task task) {
                TaskDialogHelper.showEditTaskDialog(CalendarActivity.this, task,
                        () -> filtrarActividadesPorFecha(currentSelectedDate));
            }

            @Override
            public void onTaskDelete(Task task) {
                TaskDialogHelper.showDeleteConfirmation(CalendarActivity.this, task,
                        () -> filtrarActividadesPorFecha(currentSelectedDate));
            }
        });
        rvCalendarTasks.setAdapter(taskAdapter);

        // 3. Fecha inicial = hoy
        currentSelectedDate = TaskStorage.getTodayFormatted();
        tvSelectedDate.setText("Fecha seleccionada: " + currentSelectedDate);
        filtrarActividadesPorFecha(currentSelectedDate);

        // 4. Escuchar selección de fechas
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            currentSelectedDate = String.format(
                    Locale.getDefault(),
                    "%02d/%02d/%04d",
                    dayOfMonth,
                    month + 1,
                    year
            );
            tvSelectedDate.setText("Fecha seleccionada: " + currentSelectedDate);
            filtrarActividadesPorFecha(currentSelectedDate);
        });

        fabAddCalendarTask.setOnClickListener(v ->
                TaskDialogHelper.showCreateTaskFlow(
                        this,
                        null,
                        currentSelectedDate,
                        () -> filtrarActividadesPorFecha(currentSelectedDate)
                ));

        // 5. Configurar navegación inferior
        bottomNav.setSelectedItemId(R.id.nav_calendario);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_objetivos) {
                startActivity(new Intent(CalendarActivity.this, MainActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (id == R.id.nav_calendario) {
                return true;
            } else if (id == R.id.nav_progreso) {
                startActivity(new Intent(CalendarActivity.this, ProgressActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (id == R.id.nav_perfil) {
                startActivity(new Intent(CalendarActivity.this, ProfileActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        View mainView = findViewById(R.id.main);
        BackgroundHelper.applyBackground(this, mainView);

        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_calendario);
        }
        filtrarActividadesPorFecha(currentSelectedDate);
    }

    // 6. Filtrar actividades reales por fecha seleccionada
    private void filtrarActividadesPorFecha(String fecha) {
        List<Task> tasksForDay = TaskStorage.getTasksByDate(this, fecha);
        filteredTasks.clear();
        filteredTasks.addAll(tasksForDay);
        taskAdapter.notifyDataSetChanged();

        tvListHeader.setText(String.format(
                Locale.getDefault(),
                "Actividades del %s (%d)",
                fecha,
                filteredTasks.size()
        ));
        tvEmptyCalendar.setVisibility(filteredTasks.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
