
package com.example.taskflow;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;
import android.widget.EditText;
import android.widget.Button;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.graphics.Color;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import java.util.ArrayList;
import java.util.HashMap;

public class ProjectsActivity extends AppCompatActivity {

    private ListView listViewProjects;
    private ArrayList<String> projectList;
    private ArrayAdapter<String> adapter;

    // Membres associés à chaque projet
    private HashMap<String, ArrayList<String>> projectMembers;

    // Stockage local permanent
    private SharedPreferences preferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_projects);

        // 1. Configuration de la Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Mes projets");
        }

        toolbar.setNavigationOnClickListener(v -> finish());

        // 2. Initialisation
        listViewProjects = findViewById(R.id.listViewProjects);

        projectList = new ArrayList<>();
        projectMembers = new HashMap<>();

        preferences = getSharedPreferences(
                "TaskFlowProjects", MODE_PRIVATE
        );

        // Charger les données sauvegardées
        loadData();

        // 3. Configuration de la liste
        adapter = new ArrayAdapter<String>(
                this, R.layout.item_card, projectList
        ) {
            @Override
            public View getView(int position,
                                View convertView,
                                ViewGroup parent) {

                if (convertView == null) {
                    convertView = getLayoutInflater().inflate(
                            R.layout.item_card, parent, false
                    );
                }

                TextView title = convertView.findViewById(R.id.itemTitle);
                TextView status = convertView.findViewById(R.id.itemStatus);
                TextView details = convertView.findViewById(R.id.itemDetails);

                String project = getItem(position);

                ArrayList<String> members = projectMembers.get(project);

                int count = members != null ? members.size() : 0;

                title.setText(project);

                status.setText(count + (count == 1 ? " membre" : " membres"));
                status.setTextColor(Color.parseColor("#2563EB"));

                details.setText("Appui long pour gérer le projet");

                return convertView;
            }
        };

        listViewProjects.setDivider(null);
        listViewProjects.setDividerHeight(0);
        listViewProjects.setBackgroundColor(Color.parseColor("#F1F5F9"));
        listViewProjects.setAdapter(adapter);

        // 4. Bouton Ajouter
        Button btnAddProject = findViewById(R.id.btnAddProject);

        btnAddProject.setOnClickListener(v ->
                showAddProjectDialog()
        );

        // 5. Clic simple : afficher les tâches
        listViewProjects.setOnItemClickListener(
                (parent, view, position, id) -> {

                    String selectedProject = projectList.get(position);

                    Intent intent = new Intent(
                            ProjectsActivity.this,
                            TasksActivity.class
                    );

                    intent.putExtra("PROJECT_NAME", selectedProject);

                    startActivity(intent);
                });

        // 6. Clic long : gérer le projet
        listViewProjects.setOnItemLongClickListener(
                (parent, view, position, id) -> {

                    String[] options = {
                            "Modifier le projet",
                            "Gérer les membres",
                            "Supprimer le projet"
                    };

                    new AlertDialog.Builder(this)
                            .setTitle(projectList.get(position))
                            .setItems(options, (dialog, which) -> {

                                if (which == 0) {

                                    showEditProjectDialog(position);

                                } else if (which == 1) {

                                    showMembersDialog(
                                            projectList.get(position)
                                    );

                                } else if (which == 2) {

                                    showDeleteProjectDialog(position);
                                }
                            })
                            .show();

                    return true;
                });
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

        if (item.getItemId() == R.id.action_add) {

            showAddProjectDialog();

            return true;

        } else if (item.getItemId() == R.id.action_about) {

            new AlertDialog.Builder(this)
                    .setTitle("À propos")
                    .setMessage(
                            "TaskFlow v1.0\nApplication de gestion de projets et tâches."
                    )
                    .setPositiveButton("OK", null)
                    .show();

            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    // =====================================
    // AJOUTER UN PROJET
    // =====================================

    private void showAddProjectDialog() {

        EditText input = new EditText(this);
        input.setHint("Nom du projet");
        input.setSingleLine(true);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Nouveau projet")
                .setView(input)
                .setPositiveButton("Ajouter", null)
                .setNegativeButton("Annuler", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        input.setError("Le nom est obligatoire");
                        return;
                    }

                    if (projectList.contains(name)) {
                        input.setError("Ce projet existe déjà");
                        return;
                    }

                    // Ajouter le projet
                    projectList.add(name);

                    // Créer une liste vide de membres
                    projectMembers.put(name, new ArrayList<>());

                    // Sauvegarder
                    saveData();

                    adapter.notifyDataSetChanged();

                    Toast.makeText(
                            this,
                            "Projet ajouté !",
                            Toast.LENGTH_SHORT
                    ).show();

                    dialog.dismiss();
                });
    }

    // =====================================
    // MODIFIER UN PROJET
    // =====================================

    private void showEditProjectDialog(int position) {

        String oldName = projectList.get(position);

        EditText input = new EditText(this);
        input.setText(oldName);
        input.setSingleLine(true);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Modifier le projet")
                .setView(input)
                .setPositiveButton("Enregistrer", null)
                .setNegativeButton("Annuler", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String newName = input.getText().toString().trim();

                    if (newName.isEmpty()) {
                        input.setError("Le nom est obligatoire");
                        return;
                    }

                    if (!newName.equals(oldName)
                            && projectList.contains(newName)) {

                        input.setError("Ce projet existe déjà");
                        return;
                    }

                    // Conserver les membres du projet
                    ArrayList<String> members =
                            projectMembers.get(oldName);

                    projectMembers.remove(oldName);

                    if (members == null) {
                        members = new ArrayList<>();
                    }

                    projectMembers.put(newName, members);

                    // Modifier le nom
                    projectList.set(position, newName);

                    saveData();

                    adapter.notifyDataSetChanged();

                    Toast.makeText(
                            this,
                            "Projet modifié !",
                            Toast.LENGTH_SHORT
                    ).show();

                    dialog.dismiss();
                });
    }

    // =====================================
    // SUPPRIMER UN PROJET
    // =====================================

    private void showDeleteProjectDialog(int position) {

        String projectName = projectList.get(position);

        new AlertDialog.Builder(this)
                .setTitle("Supprimer le projet")
                .setMessage(
                        "Voulez-vous vraiment supprimer "
                                + projectName + " ?"
                )
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Supprimer", (dialog, which) -> {

                    // Supprimer le projet
                    projectList.remove(position);

                    // Supprimer ses membres associés
                    projectMembers.remove(projectName);

                    saveData();

                    adapter.notifyDataSetChanged();

                    Toast.makeText(
                            this,
                            "Projet supprimé !",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .show();
    }

    // =====================================
    // AFFICHER LES MEMBRES
    // =====================================

    private void showMembersDialog(String projectName) {

        if (!projectMembers.containsKey(projectName)) {
            projectMembers.put(
                    projectName,
                    new ArrayList<>()
            );
        }

        ArrayList<String> members =
                projectMembers.get(projectName);

        AlertDialog.Builder builder =
                new AlertDialog.Builder(this);

        builder.setTitle("Membres : " + projectName);

        if (members.isEmpty()) {

            builder.setMessage(
                    "Aucun membre dans ce projet."
            );

        } else {

            String[] memberArray =
                    members.toArray(new String[0]);

            // Cliquer sur un membre pour le retirer
            builder.setItems(memberArray, (dialog, position) -> {

                showDeleteMemberDialog(
                        projectName,
                        position
                );
            });
        }

        builder.setPositiveButton(
                "Ajouter un membre",
                (dialog, which) ->
                        showAddMemberDialog(projectName)
        );

        builder.setNegativeButton("Fermer", null);

        builder.show();
    }

    // =====================================
    // AJOUTER UN MEMBRE
    // =====================================

    private void showAddMemberDialog(String projectName) {

        EditText input = new EditText(this);
        input.setHint("Nom du membre");
        input.setSingleLine(true);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Ajouter un membre")
                .setView(input)
                .setPositiveButton("Ajouter", null)
                .setNegativeButton("Annuler", (d, w) ->
                        showMembersDialog(projectName)
                )
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String memberName =
                            input.getText().toString().trim();

                    if (memberName.isEmpty()) {
                        input.setError("Le nom est obligatoire");
                        return;
                    }

                    ArrayList<String> members =
                            projectMembers.get(projectName);

                    if (members.contains(memberName)) {
                        input.setError("Ce membre existe déjà");
                        return;
                    }

                    members.add(memberName);
                    adapter.notifyDataSetChanged();

                    saveData();

                    Toast.makeText(
                            this,
                            "Membre ajouté !",
                            Toast.LENGTH_SHORT
                    ).show();

                    dialog.dismiss();

                    // Réafficher la liste des membres
                    showMembersDialog(projectName);
                });
    }

    // =====================================
    // SUPPRIMER UN MEMBRE
    // =====================================

    private void showDeleteMemberDialog(
            String projectName,
            int position
    ) {

        ArrayList<String> members =
                projectMembers.get(projectName);

        String memberName = members.get(position);

        new AlertDialog.Builder(this)
                .setTitle("Retirer le membre")
                .setMessage(
                        "Voulez-vous retirer "
                                + memberName + " de ce projet ?"
                )
                .setNegativeButton("Annuler", (dialog, which) ->
                        showMembersDialog(projectName)
                )
                .setPositiveButton("Retirer", (dialog, which) -> {

                    members.remove(position);
                    adapter.notifyDataSetChanged();

                    saveData();

                    Toast.makeText(
                            this,
                            "Membre retiré !",
                            Toast.LENGTH_SHORT
                    ).show();

                    showMembersDialog(projectName);
                })
                .show();
    }

    // =====================================
    // SAUVEGARDER LES DONNÉES
    // =====================================

    private void saveData() {

        try {

            JSONArray projectsJson = new JSONArray();

            for (String projectName : projectList) {

                JSONObject projectObject =
                        new JSONObject();

                projectObject.put("name", projectName);

                JSONArray membersJson = new JSONArray();

                ArrayList<String> members =
                        projectMembers.get(projectName);

                if (members != null) {

                    for (String member : members) {
                        membersJson.put(member);
                    }
                }

                projectObject.put("members", membersJson);

                projectsJson.put(projectObject);
            }

            preferences.edit()
                    .putString(
                            "projects_data",
                            projectsJson.toString()
                    )
                    .apply();

        } catch (JSONException e) {

            Toast.makeText(
                    this,
                    "Erreur de sauvegarde",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // =====================================
    // CHARGER LES DONNÉES
    // =====================================

    private void loadData() {

        String savedData = preferences.getString(
                "projects_data",
                null
        );

        projectList.clear();
        projectMembers.clear();

        // Premier lancement de l'application
        if (savedData == null) {

            createDefaultProjects();

            saveData();

            return;
        }

        try {

            JSONArray projectsJson =
                    new JSONArray(savedData);

            for (int i = 0; i < projectsJson.length(); i++) {

                JSONObject projectObject =
                        projectsJson.getJSONObject(i);

                String projectName =
                        projectObject.getString("name");

                projectList.add(projectName);

                ArrayList<String> members =
                        new ArrayList<>();

                JSONArray membersJson =
                        projectObject.getJSONArray("members");

                for (int j = 0; j < membersJson.length(); j++) {

                    members.add(
                            membersJson.getString(j)
                    );
                }

                projectMembers.put(projectName, members);
            }

        } catch (JSONException e) {

            projectList.clear();
            projectMembers.clear();

            createDefaultProjects();

            Toast.makeText(
                    this,
                    "Erreur de chargement des données",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // =====================================
    // DONNÉES FICTIVES INITIALES
    // =====================================

    private void createDefaultProjects() {

        String project1 = "1. Refonte Application Mobile";
        String project2 = "2. Migration Cloud & Serveurs";
        String project3 = "3. Intégration Moteur IA";

        projectList.add(project1);
        projectList.add(project2);
        projectList.add(project3);

        ArrayList<String> members1 = new ArrayList<>();

        members1.add("Amrane");
        members1.add("Membre 2");

        projectMembers.put(project1, members1);

        ArrayList<String> members2 = new ArrayList<>();

        members2.add("Membre 3");

        projectMembers.put(project2, members2);

        projectMembers.put(
                project3,
                new ArrayList<>()
        );
    }
}
