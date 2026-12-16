package com.example.checklist;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.io.File;
import java.util.List;
import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {

    private TextView tvProfileHeaderName;
    private TextView tvProfileHeaderRole;
    private TextView tvProfileSummary;
    private TextView tvProfileAdminBadge;
    private EditText etUserName;
    private EditText etUserRole;
    private EditText etDailyGoal;
    private ImageView ivProfileAvatar;
    private ImageView ivBackgroundPreview;
    private RadioGroup rgUserRoleMode;
    private RadioButton rbRoleUser;
    private RadioButton rbRoleAdmin;
    private View cardAdminControlPanel;
    private BottomNavigationView bottomNav;

    private ActivityResultLauncher<String> galleryLauncher;
    private CountDownTimer deleteCountDownTimer;

    private Uri cameraBgUri;
    private ActivityResultLauncher<Uri> takeBgPictureLauncher;
    private ActivityResultLauncher<String> galleryBgLauncher;
    private ActivityResultLauncher<String> requestBgCameraPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
                return insets;
            });
        }

        tvProfileHeaderName = findViewById(R.id.tvProfileHeaderName);
        tvProfileHeaderRole = findViewById(R.id.tvProfileHeaderRole);
        tvProfileSummary = findViewById(R.id.tvProfileSummary);
        tvProfileAdminBadge = findViewById(R.id.tvProfileAdminBadge);
        etUserName = findViewById(R.id.etUserName);
        etUserRole = findViewById(R.id.etUserRole);
        etDailyGoal = findViewById(R.id.etDailyGoal);
        ivProfileAvatar = findViewById(R.id.ivProfileAvatar);
        ivBackgroundPreview = findViewById(R.id.ivBackgroundPreview);
        rgUserRoleMode = findViewById(R.id.rgUserRoleMode);
        rbRoleUser = findViewById(R.id.rbRoleUser);
        rbRoleAdmin = findViewById(R.id.rbRoleAdmin);
        cardAdminControlPanel = findViewById(R.id.cardAdminControlPanel);
        Button btnOpenAdminPanel = findViewById(R.id.btnOpenAdminPanel);

        if (btnOpenAdminPanel != null) {
            btnOpenAdminPanel.setOnClickListener(v ->
                    startActivity(new Intent(ProfileActivity.this, AdminActivity.class)));
        }

        Button btnSaveProfile = findViewById(R.id.btnSaveProfile);
        Button btnClearTasks = findViewById(R.id.btnClearTasks);

        Button btnBgCamera = findViewById(R.id.btnBgCamera);
        Button btnBgGallery = findViewById(R.id.btnBgGallery);
        Button btnResetBackground = findViewById(R.id.btnResetBackground);

        // Configurar selector de foto de perfil
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        try {
                            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (Exception ignored) {
                        }
                        TaskStorage.setUserAvatarUri(this, uri.toString());
                        ivProfileAvatar.setImageURI(uri);
                        Toast.makeText(this, "Foto de perfil actualizada", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        configurarFondoCustom();

        ivProfileAvatar.setOnClickListener(v -> galleryLauncher.launch("image/*"));
        btnBgCamera.setOnClickListener(v -> verificarPermisoYTomarFotoFondo());
        btnBgGallery.setOnClickListener(v -> galleryBgLauncher.launch("image/*"));
        btnResetBackground.setOnClickListener(v -> {
            TaskStorage.setAppBackgroundUri(this, "");
            cargarPerfil();
            Toast.makeText(this, "Fondo restablecido al predeterminado", Toast.LENGTH_SHORT).show();
        });

        cargarPerfil();

        btnSaveProfile.setOnClickListener(v -> guardarPerfil());
        btnClearTasks.setOnClickListener(v -> confirmarBorradoTotal());

        bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_perfil);

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_objetivos) {
                startActivity(new Intent(ProfileActivity.this, MainActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (itemId == R.id.nav_calendario) {
                startActivity(new Intent(ProfileActivity.this, CalendarActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (itemId == R.id.nav_progreso) {
                startActivity(new Intent(ProfileActivity.this, ProgressActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return true;
            } else if (itemId == R.id.nav_perfil) {
                return true;
            }
            return false;
        });
    }

    private void configurarFondoCustom() {
        File photoFile = new File(getCacheDir(), "bg_photo_" + System.currentTimeMillis() + ".jpg");
        cameraBgUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);

        takeBgPictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success) {
                        TaskStorage.setAppBackgroundUri(this, cameraBgUri.toString());
                        cargarPerfil();
                        Toast.makeText(this, "Fondo actualizado desde la cámara", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        galleryBgLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        try {
                            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        } catch (Exception ignored) {}
                        TaskStorage.setAppBackgroundUri(this, uri.toString());
                        cargarPerfil();
                        Toast.makeText(this, "Fondo actualizado desde la galería", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        requestBgCameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        try {
                            takeBgPictureLauncher.launch(cameraBgUri);
                        } catch (Exception ignored) {}
                    }
                }
        );
    }

    private void verificarPermisoYTomarFotoFondo() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            try {
                takeBgPictureLauncher.launch(cameraBgUri);
            } catch (Exception ignored) {}
        } else {
            requestBgCameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_perfil);
        }
        cargarPerfil();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (deleteCountDownTimer != null) {
            deleteCountDownTimer.cancel();
        }
    }

    private void cargarPerfil() {
        View mainView = findViewById(R.id.main);
        BackgroundHelper.applyBackground(this, mainView);

        String name = TaskStorage.getUserName(this);
        String role = TaskStorage.getUserRole(this);
        int goal = TaskStorage.getDailyGoal(this);
        String avatarUriStr = TaskStorage.getUserAvatarUri(this);
        String bgUriStr = TaskStorage.getAppBackgroundUri(this);

        tvProfileHeaderName.setText(name);
        tvProfileHeaderRole.setText(role);

        etUserName.setText(name);
        etUserRole.setText(role);
        etDailyGoal.setText(String.valueOf(goal));

        if (!avatarUriStr.isEmpty()) {
            try {
                ivProfileAvatar.setImageURI(Uri.parse(avatarUriStr));
            } catch (Exception e) {
                ivProfileAvatar.setImageResource(android.R.drawable.sym_def_app_icon);
            }
        } else {
            ivProfileAvatar.setImageResource(android.R.drawable.sym_def_app_icon);
        }

        if (!bgUriStr.isEmpty()) {
            try {
                ivBackgroundPreview.setVisibility(View.VISIBLE);
                ivBackgroundPreview.setImageURI(Uri.parse(bgUriStr));
            } catch (Exception e) {
                ivBackgroundPreview.setVisibility(View.GONE);
            }
        } else {
            ivBackgroundPreview.setVisibility(View.GONE);
        }

        boolean isAdminMode = TaskStorage.isAdmin(this);
        if (rbRoleAdmin != null && rbRoleUser != null) {
            if (isAdminMode) {
                rbRoleAdmin.setChecked(true);
            } else {
                rbRoleUser.setChecked(true);
            }
        }

        if (tvProfileAdminBadge != null) {
            tvProfileAdminBadge.setVisibility(isAdminMode ? View.VISIBLE : View.GONE);
        }
        if (cardAdminControlPanel != null) {
            cardAdminControlPanel.setVisibility(isAdminMode ? View.VISIBLE : View.GONE);
        }

        actualizarResumen();
    }

    private void actualizarResumen() {
        List<Task> tasks = TaskStorage.loadTasks(this);
        int completed = 0;
        for (Task t : tasks) {
            if (t.isCompleted()) completed++;
        }
        int streak = TaskStorage.calculateStreakDays(this);

        tvProfileSummary.setText(String.format(
                Locale.getDefault(),
                "Tienes %d tareas registradas (%d completadas) y una racha actual de %d días.",
                tasks.size(),
                completed,
                streak
        ));
    }

    private void guardarPerfil() {
        String name = etUserName.getText().toString().trim();
        String profileRole = etUserRole.getText().toString().trim();
        String goalStr = etDailyGoal.getText().toString().trim();

        int goal = 5;
        if (!goalStr.isEmpty()) {
            try {
                goal = Integer.parseInt(goalStr);
            } catch (NumberFormatException ignored) {
            }
        }

        String selectedRoleMode = (rbRoleAdmin != null && rbRoleAdmin.isChecked())
                ? TaskStorage.ROLE_ADMIN : TaskStorage.ROLE_USER;

        TaskStorage.setUserName(this, name);
        TaskStorage.setUserRole(this, profileRole);
        TaskStorage.setDailyGoal(this, goal);
        TaskStorage.setUserRoleMode(this, selectedRoleMode);

        cargarPerfil();

        Toast.makeText(this, "Perfil actualizado", Toast.LENGTH_SHORT).show();
    }

    private void confirmarBorradoTotal() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("⚠️ Confirmar Borrado Total");
        builder.setMessage("Se borraran todas las tareas registradas en este dispositivo");
        builder.setCancelable(false);

        builder.setPositiveButton("Borrar todo (10s)", null);
        builder.setNegativeButton("Cancelar", (dialog, which) -> {
            if (deleteCountDownTimer != null) {
                deleteCountDownTimer.cancel();
            }
            dialog.dismiss();
        });

        AlertDialog dialog = builder.create();
        dialog.show();

        Button btnPositive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        btnPositive.setEnabled(false); // Inhabilitado durante la cuenta regresiva de 10 segundos

        deleteCountDownTimer = new CountDownTimer(10000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int secondsLeft = (int) (millisUntilFinished / 1000) + 1;
                btnPositive.setText("Borrar todo (" + secondsLeft + "s)");
            }

            @Override
            public void onFinish() {
                btnPositive.setText("Borrar todo");
                btnPositive.setEnabled(true);
                btnPositive.setOnClickListener(v -> {
                    TaskStorage.clearAllTasks(ProfileActivity.this);
                    actualizarResumen();
                    Toast.makeText(ProfileActivity.this, "Todas las tareas fueron eliminadas", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                });
            }
        }.start();
    }
}
