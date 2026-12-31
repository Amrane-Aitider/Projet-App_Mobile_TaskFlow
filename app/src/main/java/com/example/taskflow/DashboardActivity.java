
package com.example.taskflow;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class DashboardActivity extends AppCompatActivity {

    private TextView txtWelcome;
    private TextView txtProjects, txtTotalTasks;
    private TextView txtDoing, txtDone;
    private TextView txtProgress, txtProgressDetails;

    private ProgressBar progressTasks;

    private Button btnProjects, btnTasks;
    private Button btnProfile, btnLogout;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        // Sécurité : si aucune session n'est active, redirection vers LoginActivity
        if (!sessionManager.isLoggedIn()) {
            Intent intent = new Intent(DashboardActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        setContentView(R.layout.activity_dashboard);

        // Liaison entre Java et XML
        txtWelcome = findViewById(R.id.txtWelcome);
        txtProjects = findViewById(R.id.txtProjects);
        txtTotalTasks = findViewById(R.id.txtTotalTasks);
        txtDoing = findViewById(R.id.txtDoing);
        txtDone = findViewById(R.id.txtDone);
        txtProgress = findViewById(R.id.txtProgress);
        txtProgressDetails = findViewById(R.id.txtProgressDetails);

        progressTasks = findViewById(R.id.progressTasks);

        btnProjects = findViewById(R.id.btnProjects);
        btnTasks = findViewById(R.id.btnTasks);
        btnProfile = findViewById(R.id.btnProfile);
        btnLogout = findViewById(R.id.btnLogout);

        // Affichage du nom réel de l'utilisateur depuis la session
        String userName = sessionManager.getUserName();
        if (userName != null && !userName.trim().isEmpty()) {
            txtWelcome.setText("Bonjour, " + userName + " !");
        } else {
            txtWelcome.setText("Bonjour !");
        }

        // Charger les statistiques
        loadStatistics();

        // Navigation vers les projets
        btnProjects.setOnClickListener(v -> {
            Intent intent = new Intent(
                    DashboardActivity.this,
                    ProjectsActivity.class
            );
            startActivity(intent);
        });

        // Navigation vers les tâches
        btnTasks.setOnClickListener(v -> {
            Toast.makeText(this,
                    "Gestion des tâches bientôt disponible",
                    Toast.LENGTH_SHORT).show();
        });

        // Navigation vers le profil
        btnProfile.setOnClickListener(v -> {
            Toast.makeText(this,
                    "Profil bientôt disponible",
                    Toast.LENGTH_SHORT).show();
        });

        // Déconnexion
        btnLogout.setOnClickListener(v -> logout());
    }

    private void loadStatistics() {

        // Données fictives avant intégration API REST
        int projects = 4;
        int todo = 2;
        int doing = 3;
        int done = 7;

        int totalTasks = todo + doing + done;

        // Calcul du pourcentage de progression
        int progress = 0;

        if (totalTasks > 0) {
            progress = (done * 100) / totalTasks;
        }

        // Affichage des statistiques
        txtProjects.setText(String.valueOf(projects));
        txtTotalTasks.setText(String.valueOf(totalTasks));
        txtDoing.setText(String.valueOf(doing));
        txtDone.setText(String.valueOf(done));

        txtProgress.setText(progress + "%");
        progressTasks.setProgress(progress);

        txtProgressDetails.setText(
                done + " tâches terminées sur " + totalTasks
        );
    }

    private void logout() {
        // Suppression de la session utilisateur dans SharedPreferences
        sessionManager.clearSession();

        Intent intent = new Intent(
                DashboardActivity.this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
