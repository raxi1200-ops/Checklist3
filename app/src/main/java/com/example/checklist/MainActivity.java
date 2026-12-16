package com.example.checklist;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private TextView tvDate;
    private TextView tvUserName;
    private TextView tvFocusPercentage;
    private TextView tvAdminHeaderBadge;
    private ProgressBar pbFocus;
    private TextView tvEmptyTasks;
    private TaskAdapter taskAdapter;
    private final List<Task> taskList = new ArrayList<>();

    private CardView cardAiSuggestion;
    private TextView tvAiTaskTitle;
    private TextView tvAiSubtitle;
    private TextView tvAiTimeChip;
    private List<AiAssistant.Suggestion> aiSuggestions = new ArrayList<>();
    private int aiSuggestionIndex = 0;

    private BottomNavigationView bottomNav;

    private ActivityResultLauncher<String> requestAudioPermissionLauncher;
    private ActivityResultLauncher<Intent> speechRecognizerLauncher;

    private Uri cameraImageUri;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> galleryPhotoLauncher;
    private ActivityResultLauncher<String> requestCameraPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!UserStorage.isLoggedIn(this)) {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
                return insets;
            });
        }

        // Registrar launchers para permisos, cámara, galería y reconocimiento de voz
        configurarReconocimientoDeVoz();
        configurarCamaraYGaleria();

        // Inicializar vistas del encabezado
        tvDate = findViewById(R.id.tvDate);
        tvUserName = findViewById(R.id.tvUserName);
        tvFocusPercentage = findViewById(R.id.tvFocusPercentage);
        tvAdminHeaderBadge = findViewById(R.id.tvAdminHeaderBadge);
        pbFocus = findViewById(R.id.pbFocus);
        tvEmptyTasks = findViewById(R.id.tvEmptyTasks);
        LinearLayout profileContainer = findViewById(R.id.profileContainer);
        TextView tvAiAssistantBtn = findViewById(R.id.tvAiAssistantBtn);
        TextView tvAiQueryBtn = findViewById(R.id.tvAiQueryBtn);

        if (tvAdminHeaderBadge != null) {
            tvAdminHeaderBadge.setOnClickListener(v ->
                    startActivity(new Intent(MainActivity.this, AdminActivity.class)));
        }

        cargarAvatarPerfil();

        profileContainer.setOnClickListener(v -> abrirPerfil());
        tvAiAssistantBtn.setOnClickListener(v ->
                TaskDialogHelper.showAiAssistantDialog(this, this::recargarTareas));
        tvAiQueryBtn.setOnClickListener(v ->
                TaskDialogHelper.showAiQueryDialog(this, this::recargarTareas));

        View cardStartAiChat = findViewById(R.id.cardStartAiChat);
        cardStartAiChat.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AiChatActivity.class)));

        // 1. Configurar navegación inferior
        bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_objetivos);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_objetivos) {
                return true;
            } else if (id == R.id.nav_calendario) {
                startActivity(new Intent(MainActivity.this, CalendarActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (id == R.id.nav_progreso) {
                startActivity(new Intent(MainActivity.this, ProgressActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (id == R.id.nav_perfil) {
                abrirPerfil();
                return true;
            }
            return false;
        });

        // 2. Configurar RecyclerView con TaskAdapter compartido
        RecyclerView rvTasks = findViewById(R.id.rvTasks);
        rvTasks.setLayoutManager(new LinearLayoutManager(this));
        taskAdapter = new TaskAdapter(taskList, new TaskAdapter.OnTaskActionListener() {
            @Override
            public void onTaskToggleCompleted(Task task, boolean isCompleted) {
                task.setCompleted(isCompleted);
                TaskStorage.updateTask(MainActivity.this, task);
                recargarTareas();
            }

            @Override
            public void onTaskEdit(Task task) {
                TaskDialogHelper.showEditTaskDialog(MainActivity.this, task, MainActivity.this::recargarTareas);
            }

            @Override
            public void onTaskDelete(Task task) {
                TaskDialogHelper.showDeleteConfirmation(MainActivity.this, task, MainActivity.this::recargarTareas);
            }
        });
        rvTasks.setAdapter(taskAdapter);

        // 3. Configurar tarjeta de sugerencias dinámicas de IA
        cardAiSuggestion = findViewById(R.id.cardAiSuggestion);
        tvAiTaskTitle = findViewById(R.id.tvAiTaskTitle);
        tvAiSubtitle = findViewById(R.id.tvAiSubtitle);
        tvAiTimeChip = findViewById(R.id.tvAiTimeChip);
        Button btnAcceptAi = findViewById(R.id.btnAcceptAi);
        Button btnPostponeAi = findViewById(R.id.btnPostponeAi);

        btnAcceptAi.setOnClickListener(v -> aceptarSugerenciaActual());
        btnPostponeAi.setOnClickListener(v -> posponerSugerenciaActual());

        // 4. Botones flotantes: creación manual, cámara / galería y dictado por voz
        FloatingActionButton fabAddTask = findViewById(R.id.fabAddTask);
        fabAddTask.setOnClickListener(v ->
                TaskDialogHelper.showCreateTaskFlow(this, null, TaskStorage.getTodayFormatted(), this::recargarTareas));

        FloatingActionButton fabCameraTask = findViewById(R.id.fabCameraTask);
        fabCameraTask.setOnClickListener(v -> mostrarOpcionesFoto());

        FloatingActionButton fabVoiceTask = findViewById(R.id.fabVoiceTask);
        fabVoiceTask.setOnClickListener(v -> verificarPermisoYDictar());
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (!UserStorage.isLoggedIn(this)) {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
            return;
        }

        View mainView = findViewById(R.id.main);
        BackgroundHelper.applyBackground(this, mainView);

        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_objetivos);
        }
        tvDate.setText(TaskStorage.getTodayHeaderFormatted());
        tvUserName.setText(TaskStorage.getUserName(this));

        boolean isAdmin = TaskStorage.isAdmin(this);
        if (tvAdminHeaderBadge != null) {
            tvAdminHeaderBadge.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        }

        cargarAvatarPerfil();
        aiSuggestionIndex = 0;
        recargarTareas();
    }

    private void cargarAvatarPerfil() {
        ImageView ivProfile = findViewById(R.id.ivProfile);
        String avatarUriStr = TaskStorage.getUserAvatarUri(this);
        if (!avatarUriStr.isEmpty()) {
            try {
                ivProfile.setImageURI(Uri.parse(avatarUriStr));
            } catch (Exception e) {
                ivProfile.setImageResource(android.R.drawable.sym_def_app_icon);
            }
        } else {
            ivProfile.setImageResource(android.R.drawable.sym_def_app_icon);
        }
    }

    private void abrirPerfil() {
        startActivity(new Intent(MainActivity.this, ProfileActivity.class));
        overridePendingTransition(0, 0);
        finish();
    }

    private void mostrarOpcionesFoto() {
        String[] opciones = { "📸 Tomar foto con la cámara", "🖼️ Seleccionar foto de la galería" };
        new AlertDialog.Builder(this)
                .setTitle("Agregar foto a la nota")
                .setItems(opciones, (dialog, which) -> {
                    if (which == 0) {
                        verificarPermisoYTomarFoto();
                    } else {
                        galleryPhotoLauncher.launch("image/*");
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void configurarCamaraYGaleria() {
        File photoFile = new File(getCacheDir(), "task_photo_" + System.currentTimeMillis() + ".jpg");
        cameraImageUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);

        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success) {
                        TaskDialogHelper.showPhotoTaskDetailsDialog(this, cameraImageUri.toString(), this::recargarTareas);
                    } else {
                        Toast.makeText(this, "Captura de foto cancelada", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        galleryPhotoLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        try {
                            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (Exception ignored) {}
                        TaskDialogHelper.showPhotoTaskDetailsDialog(this, uri.toString(), this::recargarTareas);
                    }
                }
        );

        requestCameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        try {
                            takePictureLauncher.launch(cameraImageUri);
                        } catch (Exception ignored) {}
                    } else {
                        Toast.makeText(this, "Permiso de cámara necesario para tomar fotos", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void verificarPermisoYTomarFoto() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            try {
                takePictureLauncher.launch(cameraImageUri);
            } catch (Exception ignored) {}
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void configurarReconocimientoDeVoz() {
        requestAudioPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        iniciarReconocimientoVoz();
                    } else {
                        Toast.makeText(this, "Permiso de micrófono necesario para dictar tareas", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        speechRecognizerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        ArrayList<String> matches = result.getData()
                                .getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                        if (matches != null && !matches.isEmpty()) {
                            String spokenText = matches.get(0);
                            TaskDialogHelper.showCreateTaskFlow(
                                    this,
                                    spokenText,
                                    TaskStorage.getTodayFormatted(),
                                    this::recargarTareas
                            );
                        }
                    }
                }
        );
    }

    private void verificarPermisoYDictar() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            iniciarReconocimientoVoz();
        } else {
            requestAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void iniciarReconocimientoVoz() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Di tu actividad (ej. Estudiar mañana urgente)...");

        try {
            speechRecognizerLauncher.launch(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Tu dispositivo no tiene reconocimiento de voz disponible", Toast.LENGTH_LONG).show();
            TaskDialogHelper.showCreateTaskFlow(this, null, TaskStorage.getTodayFormatted(), this::recargarTareas);
        }
    }

    private void recargarTareas() {
        List<Task> loaded = TaskStorage.loadTasks(this);

        // Ordenar: pendientes primero, completadas al final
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
            tvEmptyTasks.setVisibility(View.VISIBLE);
        } else {
            tvEmptyTasks.setVisibility(View.GONE);
        }

        actualizarProgresoEnfoque(loaded);
        actualizarSugerenciaAi(loaded);
    }

    private void actualizarProgresoEnfoque(List<Task> tasks) {
        String today = TaskStorage.getTodayFormatted();
        int totalToday = 0;
        int completedToday = 0;

        for (Task t : tasks) {
            if (today.equals(t.getDate())) {
                totalToday++;
                if (t.isCompleted()) completedToday++;
            }
        }

        int percentage = totalToday > 0 ? (completedToday * 100) / totalToday : 0;
        tvFocusPercentage.setText(String.format(Locale.getDefault(), "Tu Enfoque de Hoy: %d%% (%d/%d)", percentage, completedToday, totalToday));
        pbFocus.setProgress(percentage);
    }

    private void actualizarSugerenciaAi(List<Task> tasks) {
        if (aiSuggestions.isEmpty()) {
            aiSuggestions = AiAssistant.generateSuggestions(this);
        }
        if (aiSuggestions.isEmpty()) {
            cardAiSuggestion.setVisibility(View.GONE);
            return;
        }

        cardAiSuggestion.setVisibility(View.VISIBLE);
        if (aiSuggestionIndex >= aiSuggestions.size()) {
            aiSuggestionIndex = 0;
        }
        AiAssistant.Suggestion s = aiSuggestions.get(aiSuggestionIndex);
        tvAiTaskTitle.setText(s.title);
        tvAiSubtitle.setText(s.description);
        tvAiTimeChip.setText(s.chipLabel);
    }

    private void aceptarSugerenciaActual() {
        if (aiSuggestions.isEmpty()) return;
        AiAssistant.Suggestion s = aiSuggestions.get(aiSuggestionIndex);

        if (s.isRescheduleAction) {
            int moved = AiAssistant.rescheduleOverdueTasksToToday(this);
            Toast.makeText(this, moved + " tareas atrasadas reagendadas para hoy", Toast.LENGTH_SHORT).show();
        } else {
            Task newTask = new Task(s.title, s.description, s.priorityColor, s.targetDate);
            TaskStorage.addTask(this, newTask);
            Toast.makeText(this, "Sugerencia de IA agregada a tus notas", Toast.LENGTH_SHORT).show();
        }

        aiSuggestions = AiAssistant.generateSuggestions(this);
        aiSuggestionIndex = 0;
        recargarTareas();
    }

    private void posponerSugerenciaActual() {
        if (aiSuggestions.isEmpty()) return;
        aiSuggestionIndex++;
        if (aiSuggestionIndex >= aiSuggestions.size()) {
            aiSuggestionIndex = 0;
        }
        AiAssistant.Suggestion s = aiSuggestions.get(aiSuggestionIndex);
        tvAiTaskTitle.setText(s.title);
        tvAiSubtitle.setText(s.description);
        tvAiTimeChip.setText(s.chipLabel);
    }
}
