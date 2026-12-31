package com.example.taskflow;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.ArrayList;

public class ProjectsActivity extends AppCompatActivity {

    private ListView listViewProjects;
    private TextView tvEmptyProjects;
    private ArrayList<Project> projectList;
    private ArrayAdapter<Project> adapter;

    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private int currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        // Vérification de la session avant d'afficher l'écran privé
        if (!sessionManager.isLoggedIn()) {
            redirectToLogin();
            return;
        }
        currentUserId = sessionManager.getUserId();
        databaseHelper = new DatabaseHelper(this);

        setContentView(R.layout.activity_projects);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        Button btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        listViewProjects = findViewById(R.id.listViewProjects);
        tvEmptyProjects = findViewById(R.id.tvEmptyProjects);
        listViewProjects.setEmptyView(tvEmptyProjects);

        projectList = new ArrayList<>();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, projectList);
        listViewProjects.setAdapter(adapter);

        // Clic court sur un projet -> ouverture de TasksActivity avec PROJECT_ID et PROJECT_NAME
        listViewProjects.setOnItemClickListener((parent, view, position, id) -> {
            Project selectedProject = projectList.get(position);
            Intent intent = new Intent(ProjectsActivity.this, TasksActivity.class);
            intent.putExtra("PROJECT_ID", selectedProject.getId());
            intent.putExtra("PROJECT_NAME", selectedProject.getName());
            startActivity(intent);
        });

        // Appui long sur un projet -> choix Modifier ou Supprimer
        listViewProjects.setOnItemLongClickListener((parent, view, position, id) -> {
            Project selectedProject = projectList.get(position);
            showProjectActionsDialog(selectedProject);
            return true;
        });

        loadProjects();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!sessionManager.isLoggedIn()) {
            redirectToLogin();
            return;
        }
        loadProjects();
    }

    /**
     * Charge les projets de l'utilisateur connecté depuis SQLite.
     */
    private void loadProjects() {
        projectList.clear();
        projectList.addAll(databaseHelper.getProjectsByUser(currentUserId));
        adapter.notifyDataSetChanged();
    }

    /**
     * Affiche un AlertDialog personnalisé pour créer ou modifier un projet.
     */
    private void showProjectFormDialog(Project projectToEdit) {
        boolean isEdit = projectToEdit != null;
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_project, null);
        EditText etName = dialogView.findViewById(R.id.etProjectName);
        EditText etDescription = dialogView.findViewById(R.id.etProjectDescription);

        if (isEdit) {
            etName.setText(projectToEdit.getName());
            etDescription.setText(projectToEdit.getDescription());
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isEdit ? "Modifier le projet" : "Nouveau projet")
                .setView(dialogView)
                .setPositiveButton(isEdit ? "Enregistrer" : "Créer", null)
                .setNegativeButton("Annuler", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button btnPositive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnPositive.setOnClickListener(v -> {
                String name = etName.getText().toString().trim();
                String description = etDescription.getText().toString().trim();

                if (name.isEmpty()) {
                    etName.setError("Le nom du projet est obligatoire");
                    etName.requestFocus();
                    return;
                }

                if (isEdit) {
                    projectToEdit.setName(name);
                    projectToEdit.setDescription(description);
                    boolean updated = databaseHelper.updateProject(projectToEdit, currentUserId);
                    if (updated) {
                        Toast.makeText(this, "Projet modifié !", Toast.LENGTH_SHORT).show();
                        loadProjects();
                        dialog.dismiss();
                    } else {
                        Toast.makeText(this, "Impossible de modifier ce projet", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Project newProject = new Project(currentUserId, name, description);
                    long id = databaseHelper.insertProject(newProject);
                    if (id != -1) {
                        Toast.makeText(this, "Projet créé !", Toast.LENGTH_SHORT).show();
                        loadProjects();
                        dialog.dismiss();
                    } else {
                        Toast.makeText(this, "Erreur lors de la création du projet", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        });

        dialog.show();
    }

    /**
     * Affiche le menu d'actions (Modifier / Supprimer) lors d'un appui long sur un projet.
     */
    private void showProjectActionsDialog(Project project) {
        String[] actions = {"Modifier le projet", "Supprimer le projet"};
        new AlertDialog.Builder(this)
                .setTitle(project.getName())
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) {
                        showProjectFormDialog(project);
                    } else if (which == 1) {
                        confirmDeleteProject(project);
                    }
                })
                .show();
    }

    /**
     * Demande confirmation avant de supprimer un projet et toutes ses tâches associées.
     */
    private void confirmDeleteProject(Project project) {
        new AlertDialog.Builder(this)
                .setTitle("Supprimer le projet")
                .setMessage("Voulez-vous vraiment supprimer \"" + project.getName() + "\" ?\nToutes les tâches associées seront également supprimées.")
                .setPositiveButton("Supprimer", (dialog, which) -> {
                    boolean deleted = databaseHelper.deleteProject(project.getId(), currentUserId);
                    if (deleted) {
                        Toast.makeText(this, "Projet supprimé", Toast.LENGTH_SHORT).show();
                        loadProjects();
                    } else {
                        Toast.makeText(this, "Erreur lors de la suppression", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void redirectToLogin() {
        Intent intent = new Intent(ProjectsActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // --- MENU D'OPTIONS ---
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_projects, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_add) {
            showProjectFormDialog(null);
            return true;
        } else if (item.getItemId() == R.id.action_about) {
            new AlertDialog.Builder(this)
                    .setTitle("À propos")
                    .setMessage("TaskFlow v1.0\nApplication de gestion de projets et tâches.")
                    .setPositiveButton("OK", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
