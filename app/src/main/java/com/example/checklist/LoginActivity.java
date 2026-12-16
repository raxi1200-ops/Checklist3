package com.example.checklist;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class LoginActivity extends AppCompatActivity {

    private Button btnTabLogin;
    private Button btnTabRegister;

    private LinearLayout layoutLoginForm;
    private LinearLayout layoutRegisterForm;

    private EditText etLoginUsername;
    private EditText etLoginPassword;

    private EditText etRegisterName;
    private EditText etRegisterUsername;
    private EditText etRegisterPassword;
    private RadioGroup rgRegisterRole;
    private RadioButton rbRegAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Si ya hay una sesión activa, redirigir directamente
        if (UserStorage.isLoggedIn(this)) {
            ingresarAApp();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // Inicializar usuarios predeterminados de prueba si no existen
        UserStorage.initDefaultUsers(this);

        btnTabLogin = findViewById(R.id.btnTabLogin);
        btnTabRegister = findViewById(R.id.btnTabRegister);

        layoutLoginForm = findViewById(R.id.layoutLoginForm);
        layoutRegisterForm = findViewById(R.id.layoutRegisterForm);

        etLoginUsername = findViewById(R.id.etLoginUsername);
        etLoginPassword = findViewById(R.id.etLoginPassword);

        etRegisterName = findViewById(R.id.etRegisterName);
        etRegisterUsername = findViewById(R.id.etRegisterUsername);
        etRegisterPassword = findViewById(R.id.etRegisterPassword);
        rgRegisterRole = findViewById(R.id.rgRegisterRole);
        rbRegAdmin = findViewById(R.id.rbRegAdmin);

        Button btnLoginSubmit = findViewById(R.id.btnLoginSubmit);
        Button btnRegisterSubmit = findViewById(R.id.btnRegisterSubmit);

        Button btnDemoAdmin = findViewById(R.id.btnDemoAdmin);
        Button btnDemoUser = findViewById(R.id.btnDemoUser);

        btnTabLogin.setOnClickListener(v -> mostrarModoLogin());
        btnTabRegister.setOnClickListener(v -> mostrarModoRegistro());

        btnLoginSubmit.setOnClickListener(v -> procesarInicioSesion());
        btnRegisterSubmit.setOnClickListener(v -> procesarRegistro());

        btnDemoAdmin.setOnClickListener(v -> {
            etLoginUsername.setText("admin");
            etLoginPassword.setText("admin123");
            procesarInicioSesion();
        });

        btnDemoUser.setOnClickListener(v -> {
            etLoginUsername.setText("usuario");
            etLoginPassword.setText("user123");
            procesarInicioSesion();
        });
    }

    private void mostrarModoLogin() {
        layoutLoginForm.setVisibility(View.VISIBLE);
        layoutRegisterForm.setVisibility(View.GONE);
    }

    private void mostrarModoRegistro() {
        layoutLoginForm.setVisibility(View.GONE);
        layoutRegisterForm.setVisibility(View.VISIBLE);
    }

    private void procesarInicioSesion() {
        String username = etLoginUsername.getText().toString().trim();
        String password = etLoginPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Por favor ingresa tu usuario y contraseña", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean exito = UserStorage.loginUser(this, username, password);
        if (exito) {
            Toast.makeText(this, "¡Bienvenido/a!", Toast.LENGTH_SHORT).show();
            ingresarAApp();
        } else {
            Toast.makeText(this, "Credenciales incorrectas. Verifica tu usuario y contraseña.", Toast.LENGTH_LONG).show();
        }
    }

    private void procesarRegistro() {
        String name = etRegisterName.getText().toString().trim();
        String username = etRegisterUsername.getText().toString().trim();
        String password = etRegisterPassword.getText().toString().trim();

        if (name.isEmpty() || username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Por favor completa todos los campos para el registro", Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 4) {
            Toast.makeText(this, "La contraseña debe tener al menos 4 caracteres", Toast.LENGTH_SHORT).show();
            return;
        }

        String roleMode = (rbRegAdmin != null && rbRegAdmin.isChecked())
                ? TaskStorage.ROLE_ADMIN : TaskStorage.ROLE_USER;

        boolean exito = UserStorage.registerUser(this, name, username, password, roleMode);
        if (exito) {
            Toast.makeText(this, "Cuenta creada exitosamente con rol de " +
                    (TaskStorage.ROLE_ADMIN.equals(roleMode) ? "Administrador" : "Usuario"), Toast.LENGTH_LONG).show();
            ingresarAApp();
        } else {
            Toast.makeText(this, "El nombre de usuario ya está registrado. Intenta con otro.", Toast.LENGTH_LONG).show();
        }
    }

    private void ingresarAApp() {
        if (TaskStorage.isAdmin(this)) {
            startActivity(new Intent(LoginActivity.this, AdminActivity.class));
        } else {
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
        }
        finish();
    }
}
