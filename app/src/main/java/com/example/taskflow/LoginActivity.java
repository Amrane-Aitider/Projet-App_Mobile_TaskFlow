package com.example.taskflow;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoginActivity extends AppCompatActivity {

    private EditText editEmail, editPassword;
    private Button btnLogin;
    private TextView txtRegister;
    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        databaseHelper = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        btnLogin = findViewById(R.id.btnLogin);
        txtRegister = findViewById(R.id.txtRegister);

        btnLogin.setOnClickListener(v -> login());

        txtRegister.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    RegisterActivity.class
            );
            startActivity(intent);
        });
    }

    private void login() {

        // Normalisation de l'email pour correspondre au format enregistré en base
        String email = editEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        String password = editPassword.getText().toString();

        if (email.isEmpty()) {
            editEmail.setError("Veuillez saisir votre email");
            editEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            editEmail.setError("Adresse email invalide");
            editEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            editPassword.setError("Veuillez saisir votre mot de passe");
            editPassword.requestFocus();
            return;
        }

        if (password.length() < 6) {
            editPassword.setError("Minimum 6 caractères");
            return;
        }

        // Désactivation temporaire du bouton pendant la vérification hors du thread principal
        btnLogin.setEnabled(false);

        executorService.execute(() -> {
            User user = databaseHelper.getUserByEmail(email);
            boolean isValid = user != null && PasswordUtils.verifyPassword(password, user.getPasswordHash());

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                btnLogin.setEnabled(true);

                if (isValid) {
                    // Création de la session utilisateur dans SharedPreferences
                    sessionManager.createSession(user);

                    Toast.makeText(this,
                            "Connexion réussie !",
                            Toast.LENGTH_SHORT).show();

                    Intent intent = new Intent(
                            LoginActivity.this,
                            DashboardActivity.class
                    );
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(this,
                            "Email ou mot de passe incorrect",
                            Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}

