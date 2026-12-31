package com.example.taskflow;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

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
        if (!sessionManager.isLoggedIn()) {
            redirectToLogin();
            return;
        }
        currentUserId = sessionManager.getUserId();
        databaseHelper = new DatabaseHelper(this);

        setContentView(R.layout.activity_projects);

        // 1. Configuration de la Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Mes projets");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // 2. Initialisation de la liste avec cartes personnalisées (design Zakaria)
        listViewProjects = findViewById(R.id.listViewProjects);
        tvEmptyProjects = findViewById(R.id.tvEmptyProjects);
        listViewProjects.setEmptyView(tvEmptyProjects);

        projectList = new ArrayList<>();
        adapter = new ArrayAdapter<Project>(this, R.layout.item_card, projectList) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                if (convertView == null) {
                    convertView = getLayoutInflater().inflate(R.layout.item_card, parent, false);
                }

                TextView title = convertView.findViewById(R.id.itemTitle);
                TextView status = convertView.findViewById(R.id.itemStatus);
                TextView details = convertView.findViewById(R.id.itemDetails);

                Project project = getItem(position);
                if (project != null) {
                    int count = databaseHelper.getMemberCountByProject(project.getId(), currentUserId);
                    title.setText(project.getName());
                    status.setText(count + (count == 1 ? " membre" : " membres"));
                    status.setTextColor(Color.parseColor("#2563EB"));

                    String desc = project.getDescription();
                    if (desc != null && !desc.trim().isEmpty()) {
                        details.setText(desc + "\nAppui long pour gérer le projet");
                    } else {
                        details.setText("Appui long pour gérer le projet");
                    }
                }

                return convertView;
            }
        };

        listViewProjects.setDivider(null);
        listViewProjects.setDividerHeight(0);
        listViewProjects.setBackgroundColor(Color.parseColor("#F1F5F9"));
        listViewProjects.setAdapter(adapter);

        // 3. Bouton Ajouter
        Button btnAddProject = findViewById(R.id.btnAddProject);
        btnAddProject.setOnClickListener(v -> showProjectFormDialog(null));

        // 4. Clic simple : ouvrir les tâches du projet avec PROJECT_ID et PROJECT_NAME
        listViewProjects.setOnItemClickListener((parent, view, position, id) -> {
            Project selectedProject = projectList.get(position);
            Intent intent = new Intent(ProjectsActivity.this, TasksActivity.class);
            intent.putExtra("PROJECT_ID", selectedProject.getId());
            intent.putExtra("PROJECT_NAME", selectedProject.getName());
            startActivity(intent);
        });

        // 5. Clic long : gérer le projet (Modifier / Membres / Supprimer)
        listViewProjects.setOnItemLongClickListener((parent, view, position, id) -> {
            Project selectedProject = projectList.get(position);
            String[] options = {
                    "Modifier le projet",
                    "Gérer les membres",
                    "Supprimer le projet"
            };

            new AlertDialog.Builder(this)
                    .setTitle(selectedProject.getName())
                    .setItems(options, (dialog, which) -> {
                        if (which == 0) {
                            showProjectFormDialog(selectedProject);
                        } else if (which == 1) {
                            showMembersDialog(selectedProject);
                        } else if (which == 2) {
                            showDeleteProjectDialog(selectedProject);
                        }
                    })
                    .show();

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

    // =====================================
    // MENU D'OPTIONS
    // =====================================

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_projects, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_add) {
            showProjectFormDialog(null);
            return true;
        } else if (itemId == R.id.action_import_legacy) {
            promptLegacyRecovery();
            return true;
        } else if (itemId == R.id.action_about) {
            new AlertDialog.Builder(this)
                    .setTitle("À propos")
                    .setMessage("TaskFlow v1.0\nApplication de gestion de projets et tâches.")
                    .setPositiveButton("OK", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // =====================================
    // CRÉER / MODIFIER UN PROJET (SQLite)
    // =====================================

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
                .setPositiveButton(isEdit ? "Enregistrer" : "Ajouter", null)
                .setNegativeButton("Annuler", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String description = etDescription.getText().toString().trim();

            if (name.isEmpty()) {
                etName.setError("Le nom est obligatoire");
                etName.requestFocus();
                return;
            }

            int excludeId = isEdit ? projectToEdit.getId() : -1;
            if (databaseHelper.isProjectNameExists(currentUserId, name, excludeId)) {
                etName.setError("Ce projet existe déjà");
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
                long insertedId = databaseHelper.insertProject(newProject);
                if (insertedId != -1) {
                    Toast.makeText(this, "Projet ajouté !", Toast.LENGTH_SHORT).show();
                    loadProjects();
                    dialog.dismiss();
                } else {
                    Toast.makeText(this, "Erreur lors de l'ajout du projet", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    // =====================================
    // SUPPRIMER UN PROJET (SQLite + rappels)
    // =====================================

    private void showDeleteProjectDialog(Project project) {
        new AlertDialog.Builder(this)
                .setTitle("Supprimer le projet")
                .setMessage("Voulez-vous vraiment supprimer \"" + project.getName()
                        + "\" ?\nToutes les tâches, commentaires et membres associés seront également supprimés.")
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Supprimer", (dialog, which) -> {
                    // Annuler d'abord les rappels des tâches de ce projet
                    List<Task> projectTasks = databaseHelper.getTasksByProject(project.getId(), currentUserId);
                    for (Task t : projectTasks) {
                        ReminderHelper.cancelReminder(this, t.getId());
                    }

                    boolean deleted = databaseHelper.deleteProject(project.getId(), currentUserId);
                    if (deleted) {
                        Toast.makeText(this, "Projet supprimé !", Toast.LENGTH_SHORT).show();
                        loadProjects();
                    } else {
                        Toast.makeText(this, "Erreur lors de la suppression", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    // =====================================
    // GESTION DES MEMBRES (SQLite)
    // =====================================

    private void showMembersDialog(Project project) {
        List<Member> members = databaseHelper.getMembersByProject(project.getId(), currentUserId);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Membres : " + project.getName());

        if (members.isEmpty()) {
            builder.setMessage("Aucun membre dans ce projet.");
        } else {
            String[] memberNames = new String[members.size()];
            for (int i = 0; i < members.size(); i++) {
                memberNames[i] = members.get(i).getName();
            }
            builder.setItems(memberNames, (dialog, position) ->
                    showDeleteMemberDialog(project, members.get(position))
            );
        }

        builder.setPositiveButton("Ajouter un membre", (dialog, which) ->
                showAddMemberDialog(project)
        );
        builder.setNegativeButton("Fermer", null);
        builder.show();
    }

    private void showAddMemberDialog(Project project) {
        EditText input = new EditText(this);
        input.setHint("Nom du membre");
        input.setSingleLine(true);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Ajouter un membre")
                .setView(input)
                .setPositiveButton("Ajouter", null)
                .setNegativeButton("Annuler", (d, w) -> showMembersDialog(project))
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String memberName = input.getText().toString().trim();
            if (memberName.isEmpty()) {
                input.setError("Le nom est obligatoire");
                return;
            }
            if (databaseHelper.isMemberExists(project.getId(), memberName, currentUserId)) {
                input.setError("Ce membre existe déjà");
                return;
            }

            long id = databaseHelper.insertMember(project.getId(), memberName, currentUserId);
            if (id != -1) {
                Toast.makeText(this, "Membre ajouté !", Toast.LENGTH_SHORT).show();
                loadProjects();
                dialog.dismiss();
                showMembersDialog(project);
            } else {
                Toast.makeText(this, "Erreur lors de l'ajout du membre", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showDeleteMemberDialog(Project project, Member member) {
        new AlertDialog.Builder(this)
                .setTitle("Retirer le membre")
                .setMessage("Voulez-vous retirer " + member.getName() + " de ce projet ?")
                .setNegativeButton("Annuler", (dialog, which) -> showMembersDialog(project))
                .setPositiveButton("Retirer", (dialog, which) -> {
                    boolean deleted = databaseHelper.deleteMember(member.getId(), currentUserId);
                    if (deleted) {
                        Toast.makeText(this, "Membre retiré !", Toast.LENGTH_SHORT).show();
                        loadProjects();
                    } else {
                        Toast.makeText(this, "Erreur lors du retrait", Toast.LENGTH_SHORT).show();
                    }
                    showMembersDialog(project);
                })
                .show();
    }

    // =====================================
    // RÉCUPÉRATION VOLONTAIRE DES ANCIENNES DONNÉES SHAREDPREFERENCES
    // =====================================

    private void promptLegacyRecovery() {
        SharedPreferences legacyProjects = getSharedPreferences("TaskFlowProjects", MODE_PRIVATE);
        String rawProjects = legacyProjects.getString("projects_data", null);
        if (rawProjects == null || rawProjects.trim().isEmpty() || "[]".equals(rawProjects.trim())) {
            Toast.makeText(this, "Aucune ancienne donnée SharedPreferences à récupérer.", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Récupérer anciennes données")
                .setMessage("Des projets locaux de l'ancienne version ont été trouvés.\n"
                        + "Comme ils ne sont liés à aucun compte, souhaitez-vous les importer dans votre compte actuel ("
                        + sessionManager.getUserEmail() + ") ?")
                .setPositiveButton("Importer dans mon compte", (dialog, which) -> importLegacySharedPreferences(rawProjects))
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void importLegacySharedPreferences(String rawProjects) {
        SharedPreferences legacyTasks = getSharedPreferences("TaskFlowTasks", MODE_PRIVATE);
        SharedPreferences legacyComments = getSharedPreferences("TaskFlowComments", MODE_PRIVATE);
        int importedProjects = 0;

        try {
            JSONArray projectsJson = new JSONArray(rawProjects);
            for (int i = 0; i < projectsJson.length(); i++) {
                JSONObject projObj = projectsJson.getJSONObject(i);
                String projName = projObj.optString("name", "").trim();
                if (projName.isEmpty() || databaseHelper.isProjectNameExists(currentUserId, projName, -1)) {
                    continue;
                }

                long newProjectId = databaseHelper.insertProject(new Project(currentUserId, projName, ""));
                if (newProjectId == -1) {
                    continue;
                }
                importedProjects++;

                JSONArray membersJson = projObj.optJSONArray("members");
                if (membersJson != null) {
                    for (int m = 0; m < membersJson.length(); m++) {
                        String memberName = membersJson.optString(m, "").trim();
                        if (!memberName.isEmpty()) {
                            databaseHelper.insertMember((int) newProjectId, memberName, currentUserId);
                        }
                    }
                }

                String rawTasks = legacyTasks.getString("tasks_" + projName, "[]");
                JSONArray tasksJson = new JSONArray(rawTasks);
                for (int t = 0; t < tasksJson.length(); t++) {
                    JSONObject taskObj = tasksJson.getJSONObject(t);
                    String title = taskObj.optString("title", "").trim();
                    if (title.isEmpty()) {
                        continue;
                    }
                    Task task = new Task(
                            0,
                            (int) newProjectId,
                            title,
                            "",
                            taskObj.optString("status", "TODO"),
                            taskObj.optString("priority", "MEDIUM"),
                            taskObj.optString("dueDate", ""),
                            ""
                    );
                    long newTaskId = databaseHelper.insertTask(task, currentUserId);
                    if (newTaskId != -1) {
                        String legacyTaskId = taskObj.optString("id", "");
                        if (!legacyTaskId.isEmpty()) {
                            String rawComments = legacyComments.getString("comments_" + legacyTaskId, "[]");
                            JSONArray commentsJson = new JSONArray(rawComments);
                            for (int c = 0; c < commentsJson.length(); c++) {
                                String content = commentsJson.optString(c, "").trim();
                                if (!content.isEmpty()) {
                                    databaseHelper.insertComment((int) newTaskId, content, currentUserId);
                                }
                            }
                        }
                    }
                }
            }

            loadProjects();
            Toast.makeText(this, importedProjects + " projet(s) récupéré(s) dans SQLite.", Toast.LENGTH_SHORT).show();
        } catch (JSONException e) {
            Toast.makeText(this, "Erreur lors de la récupération des anciennes données.", Toast.LENGTH_SHORT).show();
        }
    }

    private void redirectToLogin() {
        Intent intent = new Intent(ProjectsActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
