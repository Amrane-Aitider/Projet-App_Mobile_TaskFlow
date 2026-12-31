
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

public class RegisterActivity extends AppCompatActivity {

    private EditText editName, editEmail;
    private EditText editPassword, editConfirmPassword;
    private Button btnRegister;
    private TextView txtLogin;
    private DatabaseHelper databaseHelper;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        databaseHelper = new DatabaseHelper(this);

        editName = findViewById(R.id.editName);
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        editConfirmPassword = findViewById(R.id.editConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);
        txtLogin = findViewById(R.id.txtLogin);

        btnRegister.setOnClickListener(v -> register());

        txtLogin.setOnClickListener(v -> finish());
    }

    private void register() {

        String name = editName.getText().toString().trim();
        // Normalisation de l'adresse email (suppression des espaces et passage en minuscules)
        String email = editEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        String password = editPassword.getText().toString();
        String confirmPassword = editConfirmPassword.getText().toString();

        if (name.isEmpty()) {
            editName.setError("Veuillez saisir votre nom");
            editName.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            editEmail.setError("Adresse email invalide");
            editEmail.requestFocus();
            return;
        }

        if (password.length() < 6) {
            editPassword.setError("Minimum 6 caractères");
            editPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            editConfirmPassword.setError(
                    "Les mots de passe ne correspondent pas");
            editConfirmPassword.requestFocus();
            return;
        }

        // Désactivation du bouton pendant le hachage PBKDF2 et l'écriture en base hors du thread principal
        btnRegister.setEnabled(false);

        executorService.execute(() -> {
            boolean emailExists = databaseHelper.isEmailExists(email);
            if (emailExists) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    btnRegister.setEnabled(true);
                    editEmail.setError("Cette adresse email est déjà utilisée");
                    editEmail.requestFocus();
                });
                return;
            }

            // Hachage sécurisé du mot de passe avec PBKDF2-HMAC-SHA256 et sel aléatoire
            String passwordHash = PasswordUtils.hashPassword(password);
            User newUser = new User(name, email, passwordHash);
            long insertedId = databaseHelper.insertUser(newUser);

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                btnRegister.setEnabled(true);

                if (insertedId == -1) {
                    Toast.makeText(this,
                            "Erreur lors de l'enregistrement du compte",
                            Toast.LENGTH_SHORT).show();
                    return;
                }

                Toast.makeText(this,
                        "Inscription réussie ! Vous pouvez vous connecter.",
                        Toast.LENGTH_SHORT).show();

                // Redirection vers LoginActivity
                Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                finish();
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}
