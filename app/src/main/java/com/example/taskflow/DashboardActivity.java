package com.example.taskflow;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DashboardActivity extends AppCompatActivity {

    private TextView txtWelcome;
    private TextView txtProjects, txtTotalTasks;
    private TextView txtDoing, txtDone;
    private TextView txtProgress, txtProgressDetails;

    private ProgressBar progressTasks;

    private Button btnProjects, btnTasks;
    private Button btnProfile, btnLogout;

    private SessionManager sessionManager;
    private DatabaseHelper databaseHelper;
    private int currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            redirectToLogin();
            return;
        }
        currentUserId = sessionManager.getUserId();
        databaseHelper = new DatabaseHelper(this);

        setContentView(R.layout.activity_dashboard);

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

        // Afficher le véritable nom de l'utilisateur connecté
        String userName = sessionManager.getUserName();
        if (userName != null && !userName.trim().isEmpty()) {
            txtWelcome.setText("Bonjour, " + userName + " !");
        } else {
            txtWelcome.setText("Bonjour !");
        }

        // Navigation vers les projets
        btnProjects.setOnClickListener(v -> {
            Intent intent = new Intent(DashboardActivity.this, ProjectsActivity.class);
            startActivity(intent);
        });

        // Mes tâches (toutes les tâches SQLite de l'utilisateur connecté)
        btnTasks.setOnClickListener(v -> showAllTasks());

        // Mon profil
        btnProfile.setOnClickListener(v -> showProfile());

        // Déconnexion
        btnLogout.setOnClickListener(v -> logout());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!sessionManager.isLoggedIn()) {
            redirectToLogin();
            return;
        }
        loadStatistics();
    }

    /**
     * Calcule les statistiques exclusivement depuis SQLite pour l'utilisateur connecté.
     */
    private void loadStatistics() {
        List<Project> projects = databaseHelper.getProjectsByUser(currentUserId);
        List<Task> tasks = databaseHelper.getAllTasksByUser(currentUserId);

        int projectCount = projects.size();
        int doing = 0;
        int done = 0;

        for (Task task : tasks) {
            if ("DOING".equalsIgnoreCase(task.getStatus())) {
                doing++;
            } else if ("DONE".equalsIgnoreCase(task.getStatus())) {
                done++;
            }
        }

        int totalTasks = tasks.size();
        int progress = totalTasks > 0
                ? Math.round(done * 100f / totalTasks)
                : 0;

        txtProjects.setText(String.valueOf(projectCount));
        txtTotalTasks.setText(String.valueOf(totalTasks));
        txtDoing.setText(String.valueOf(doing));
        txtDone.setText(String.valueOf(done));

        txtProgress.setText(progress + "%");
        progressTasks.setMax(100);
        progressTasks.setProgress(progress);

        txtProgressDetails.setText(done + " tâches terminées sur " + totalTasks);
    }

    /**
     * Affiche toutes les tâches SQLite de l'utilisateur connecté et permet d'ouvrir leurs détails.
     */
    private void showAllTasks() {
        List<Project> projects = databaseHelper.getProjectsByUser(currentUserId);
        Map<Integer, String> projectNames = new HashMap<>();
        for (Project p : projects) {
            projectNames.put(p.getId(), p.getName());
        }

        List<Task> tasks = databaseHelper.getAllTasksByUser(currentUserId);
        if (tasks.isEmpty()) {
            Toast.makeText(this, "Aucune tâche disponible", Toast.LENGTH_SHORT).show();
            return;
        }

        ArrayList<String> taskLabels = new ArrayList<>();
        ArrayList<Intent> taskIntents = new ArrayList<>();

        for (Task task : tasks) {
            String projectName = projectNames.get(task.getProjectId());
            if (projectName == null) {
                projectName = "Projet";
            }

            taskLabels.add(
                    task.getTitle() + "\n"
                            + projectName + " | "
                            + task.getStatus() + " | "
                            + task.getPriority()
            );

            Intent intent = new Intent(this, TaskDetailActivity.class);
            intent.putExtra("TASK_ID", task.getId());
            intent.putExtra("PROJECT_NAME", projectName);
            taskIntents.add(intent);
        }

        new AlertDialog.Builder(this)
                .setTitle("Mes tâches (" + taskLabels.size() + ")")
                .setItems(
                        taskLabels.toArray(new String[0]),
                        (dialog, which) -> startActivity(taskIntents.get(which))
                )
                .setNegativeButton("Fermer", null)
                .show();
    }

    /**
     * Affiche le véritable nom, l'email et les statistiques du compte connecté.
     */
    private void showProfile() {
        String name = sessionManager.getUserName();
        String email = sessionManager.getUserEmail();

        String profile =
                "Nom : " + (name != null && !name.isEmpty() ? name : "Non renseigné")
                        + "\n\nEmail : " + (email != null && !email.isEmpty() ? email : "Non renseigné")
                        + "\n\nProjets : " + txtProjects.getText()
                        + "\n\nTâches : " + txtTotalTasks.getText()
                        + "\n\nProgression : " + txtProgress.getText();

        new AlertDialog.Builder(this)
                .setTitle("Mon profil")
                .setMessage(profile)
                .setPositiveButton("Fermer", null)
                .show();
    }

    /**
     * Déconnexion avec confirmation et suppression de la session.
     */
    private void logout() {
        new AlertDialog.Builder(this)
                .setTitle("Déconnexion")
                .setMessage("Voulez-vous vous déconnecter ?")
                .setPositiveButton("Oui", (dialog, which) -> {
                    sessionManager.clearSession();
                    redirectToLogin();
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void redirectToLogin() {
        Intent intent = new Intent(DashboardActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
