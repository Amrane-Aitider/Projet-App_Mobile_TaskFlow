package com.example.taskflow;

import  android.os.Bundle;
import  android.os.Bundle;
import  android.util.Patterns;
import  android.widget.Button;
import  android.widget.EditText;
import  android.widget.TextView;
import  android.widget.Toast;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Set;

public class LoginActivity extends AppCompatActivity {

    private EditText editEmail,  editPassword;
    private Button btnLogin;
    private TextView txtRegister;
 @Override
    protected void onCreate(Bundle saveInstanceState){

      super.onCreate(saveInstanceState);
      setContentView(R.layout.activity_login);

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

        String email = editEmail.getText().toString().trim();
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

        // Authentification temporaire pour les tests
        if (email.equals("test@taskflow.com")
                && password.equals("123456")) {

            Toast.makeText(this,
                    "Connexion réussie !",
                    Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(
                    LoginActivity.this,
                    DashboardActivity.class
            );
            intent.putExtra("email", email);
            startActivity(intent);
            finish();

        } else {

            Toast.makeText(this,
                    "Email ou mot de passe incorrect",
                    Toast.LENGTH_SHORT).show();
        }
    }
}

