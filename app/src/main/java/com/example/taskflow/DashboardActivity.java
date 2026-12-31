package com.example.taskflow;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;

public class DashboardActivity extends AppCompatActivity {

    private TextView txtWelcome;
    private TextView txtProjects, txtTotalTasks;
    private TextView txtDoing, txtDone;
    private TextView txtProgress, txtProgressDetails;

    private ProgressBar progressTasks;

    private Button btnProjects, btnTasks;
    private Button btnProfile, btnLogout;

    private String email;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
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

        // Informations utilisateur
        email = getIntent().getStringExtra("email");

        if (email != null && email.contains("@")) {

            String username = email.split("@")[0];

            txtWelcome.setText("Bonjour, " + username + " !");

        } else {

            txtWelcome.setText("Bonjour !");
        }

        // Navigation vers les projets
        btnProjects.setOnClickListener(v -> {

            Intent intent = new Intent(
                    DashboardActivity.this,
                    ProjectsActivity.class
            );

            startActivity(intent);
        });

        // Mes tâches
        btnTasks.setOnClickListener(v -> showAllTasks());

        // Mon profil
        btnProfile.setOnClickListener(v -> showProfile());

        // Déconnexion
        btnLogout.setOnClickListener(v -> logout());
    }

    @Override
    protected void onResume() {

        super.onResume();
        loadStatistics();
    }

    // Statistiques dynamiques
    private void loadStatistics() {

        SharedPreferences projectPrefs =
                getSharedPreferences(
                        "TaskFlowProjects", MODE_PRIVATE
                );

        SharedPreferences taskPrefs =
                getSharedPreferences(
                        "TaskFlowTasks", MODE_PRIVATE
                );

        int todo = 0;
        int doing = 0;
        int done = 0;

        try {

            String data = projectPrefs.getString(
                    "projects_data", "[]"
            );

            JSONArray projectsArray = new JSONArray(data);

            int projects = projectsArray.length();

            for (int i = 0; i < projects; i++) {

                JSONObject project =
                        projectsArray.getJSONObject(i);

                String projectName =
                        project.getString("name");

                String tasksData = taskPrefs.getString(
                        "tasks_" + projectName, "[]"
                );

                JSONArray tasksArray =
                        new JSONArray(tasksData);

                for (int j = 0; j < tasksArray.length(); j++) {

                    JSONObject task =
                            tasksArray.getJSONObject(j);

                    String status =
                            task.optString("status", "TODO");

                    switch (status) {

                        case "TODO":
                            todo++;
                            break;

                        case "DOING":
                            doing++;
                            break;

                        case "DONE":
                            done++;
                            break;
                    }
                }
            }

            int totalTasks = todo + doing + done;

            int progress = totalTasks > 0
                    ? Math.round(done * 100f / totalTasks)
                    : 0;

            txtProjects.setText(String.valueOf(projects));

            txtTotalTasks.setText(String.valueOf(totalTasks));

            txtDoing.setText(String.valueOf(doing));

            txtDone.setText(String.valueOf(done));

            txtProgress.setText(progress + "%");

            progressTasks.setMax(100);
            progressTasks.setProgress(progress);

            txtProgressDetails.setText(
                    done + " tâches terminées sur " + totalTasks
            );

        } catch (JSONException e) {

            Toast.makeText(this,
                    "Erreur de chargement des statistiques",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // Afficher toutes les tâches
    private void showAllTasks() {

        SharedPreferences projectPrefs =
                getSharedPreferences(
                        "TaskFlowProjects", MODE_PRIVATE
                );

        SharedPreferences taskPrefs =
                getSharedPreferences(
                        "TaskFlowTasks", MODE_PRIVATE
                );

        ArrayList<String> taskList = new ArrayList<>();
        ArrayList<Intent> taskIntents = new ArrayList<>();

        try {

            JSONArray projects = new JSONArray(
                    projectPrefs.getString(
                            "projects_data", "[]"
                    )
            );

            for (int i = 0; i < projects.length(); i++) {

                String projectName = projects
                        .getJSONObject(i)
                        .getString("name");

                JSONArray tasks = new JSONArray(
                        taskPrefs.getString(
                                "tasks_" + projectName, "[]"
                        )
                );

                for (int j = 0; j < tasks.length(); j++) {

                    JSONObject task = tasks.getJSONObject(j);

                    String title = task.optString("title");
                    String status = task.optString("status");
                    String priority = task.optString("priority");

                    taskList.add(
                            title + "\n"
                                    + projectName + " | "
                                    + status + " | "
                                    + priority
                    );

                    Intent intent = new Intent(
                            this, TaskDetailActivity.class
                    );

                    intent.putExtra("TASK_ID",
                            task.optString("id"));

                    intent.putExtra("TASK_TITLE", title);
                    intent.putExtra("TASK_STATUS", status);
                    intent.putExtra("TASK_PRIORITY", priority);

                    intent.putExtra("TASK_DATE",
                            task.optString("dueDate"));

                    intent.putExtra("PROJECT_NAME", projectName);

                    taskIntents.add(intent);
                }
            }

            if (taskList.isEmpty()) {

                Toast.makeText(this,
                        "Aucune tâche disponible",
                        Toast.LENGTH_SHORT).show();

                return;
            }

            new AlertDialog.Builder(this)
                    .setTitle("Mes tâches (" + taskList.size() + ")")
                    .setItems(
                            taskList.toArray(new String[0]),
                            (dialog, which) ->
                                    startActivity(taskIntents.get(which))
                    )
                    .setNegativeButton("Fermer", null)
                    .show();

        } catch (JSONException e) {

            Toast.makeText(this,
                    "Erreur de chargement des tâches",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // Afficher le profil
    private void showProfile() {

        String username = "Utilisateur";

        if (email != null && email.contains("@")) {

            username = email.split("@")[0];
        }

        String profile =
                "Nom : " + username
                        + "\n\nEmail : "
                        + (email != null ? email : "Non renseigné")
                        + "\n\nProjets : " + txtProjects.getText()
                        + "\n\nTâches : " + txtTotalTasks.getText()
                        + "\n\nProgression : " + txtProgress.getText();

        new AlertDialog.Builder(this)
                .setTitle("Mon profil")
                .setMessage(profile)
                .setPositiveButton("Fermer", null)
                .show();
    }

    // Déconnexion avec confirmation
    private void logout() {

        new AlertDialog.Builder(this)
                .setTitle("Déconnexion")
                .setMessage("Voulez-vous vous déconnecter ?")
                .setPositiveButton("Oui", (dialog, which) -> {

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
                })
                .setNegativeButton("Annuler", null)
                .show();
    }
}