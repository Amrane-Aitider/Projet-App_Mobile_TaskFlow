
package com.example.taskflow;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Redirige vers le tableau de bord si une session active existe, sinon vers la connexion
        SessionManager sessionManager = new SessionManager(this);
        Class<?> targetActivity = sessionManager.isLoggedIn()
                ? DashboardActivity.class
                : LoginActivity.class;

        Intent intent = new Intent(this, targetActivity);
        startActivity(intent);
        finish();
    }
}
