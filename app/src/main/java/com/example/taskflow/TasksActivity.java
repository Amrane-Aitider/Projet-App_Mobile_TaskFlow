
package com.example.taskflow;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.graphics.Color;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Locale;
import java.util.UUID;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TasksActivity extends AppCompatActivity {

    private TextView tvCurrentProject;
    private Spinner spinnerFilter;
    private ListView listViewTasks;
    private Button btnAddTaskWithDate;
    private Button btnImportTasks;
    private ProgressBar progressImport;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private ArrayList<Task> allTasks;
    private ArrayList<Task> displayedTasks;
    private ArrayAdapter<Task> taskAdapter;

    private String projectName;
    private SharedPreferences taskPreferences;

    private final String[] STATUSES = {
            "TODO", "DOING", "DONE"
    };

    private final String[] PRIORITIES = {
            "HIGH", "MEDIUM", "LOW"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tasks);

        // 1. Toolbar

        Toolbar toolbar = findViewById(R.id.toolbarTasks);

        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {

            getSupportActionBar()
                    .setDisplayHomeAsUpEnabled(true);

            getSupportActionBar()
                    .setTitle("Mes tâches");
        }

        toolbar.setNavigationOnClickListener(v -> finish());

        // 2. Récupérer le projet

        projectName = getIntent()
                .getStringExtra("PROJECT_NAME");

        if (projectName == null) {

            Toast.makeText(
                    this,
                    "Projet introuvable",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        tvCurrentProject = findViewById(
                R.id.tvCurrentProject
        );

        tvCurrentProject.setText(projectName);

        // 3. Charger les tâches

        taskPreferences = getSharedPreferences(
                "TaskFlowTasks",
                MODE_PRIVATE
        );

        loadTasks();

        // 4. Initialiser les composants

        listViewTasks = findViewById(
                R.id.listViewTasks
        );

        spinnerFilter = findViewById(
                R.id.spinnerFilter
        );

        btnAddTaskWithDate = findViewById(
                R.id.btnAddTaskWithDate
        );

        btnAddTaskWithDate.setText(
                "+ Ajouter une tâche"
        );

        displayedTasks = new ArrayList<>(allTasks);

        // 5. Adapter personnalisé

        taskAdapter = new ArrayAdapter<Task>(
                this, R.layout.item_card, displayedTasks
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

                Task task = getItem(position);

                if (task != null) {

                    title.setText(task.getTitle());

                    switch (task.getStatus()) {

                        case "DONE":
                            status.setText("● Terminée");
                            status.setTextColor(Color.parseColor("#15803D"));
                            break;

                        case "DOING":
                            status.setText("● En cours");
                            status.setTextColor(Color.parseColor("#B45309"));
                            break;

                        default:
                            status.setText("● À faire");
                            status.setTextColor(Color.parseColor("#2563EB"));
                            break;
                    }

                    String priority;

                    switch (task.getPriority()) {

                        case "HIGH":
                            priority = "Haute";
                            details.setTextColor(Color.parseColor("#DC2626"));
                            break;

                        case "MEDIUM":
                            priority = "Moyenne";
                            details.setTextColor(Color.parseColor("#B45309"));
                            break;

                        default:
                            priority = "Basse";
                            details.setTextColor(Color.parseColor("#64748B"));
                            break;
                    }

                    details.setText(
                            "Priorité : " + priority
                                    + "  |  Échéance : " + task.getDueDate()
                    );
                }

                return convertView;
            }
        };

        listViewTasks.setDivider(null);
        listViewTasks.setDividerHeight(0);
        listViewTasks.setBackgroundColor(Color.parseColor("#F1F5F9"));
        listViewTasks.setAdapter(taskAdapter);

        btnImportTasks = findViewById(R.id.btnImportTasks);
        progressImport = findViewById(R.id.progressImport);

        btnImportTasks.setOnClickListener(v -> importTasks());

        // 6. Configuration du filtre

        String[] filters = {
                "TOUS", "TODO", "DOING", "DONE"
        };

        configureSpinner(spinnerFilter, filters);

        spinnerFilter.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {

                        filterTasks(filters[position]);
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent
                    ) {
                    }
                }
        );

        // 7. Ouvrir les détails d'une tâche

        listViewTasks.setOnItemClickListener(
                (parent, view, position, id) -> {

                    Task task = taskAdapter.getItem(position);

                    if (task == null) {
                        return;
                    }

                    Intent intent = new Intent(
                            TasksActivity.this,
                            TaskDetailActivity.class
                    );

                    // Transmettre l'identifiant unique

                    intent.putExtra(
                            "TASK_ID",
                            task.getId()
                    );

                    intent.putExtra(
                            "TASK_TITLE",
                            task.getTitle()
                    );

                    intent.putExtra(
                            "TASK_STATUS",
                            task.getStatus()
                    );

                    intent.putExtra(
                            "TASK_PRIORITY",
                            task.getPriority()
                    );

                    intent.putExtra(
                            "TASK_DATE",
                            task.getDueDate()
                    );

                    intent.putExtra(
                            "PROJECT_NAME",
                            projectName
                    );

                    startActivity(intent);
                }
        );

        // 8. Appui long : gestion de la tâche

        listViewTasks.setOnItemLongClickListener(
                (parent, view, position, id) -> {

                    Task task = taskAdapter.getItem(position);

                    if (task != null) {

                        showTaskOptions(task);
                    }

                    return true;
                }
        );

        // 9. Ajouter une tâche

        btnAddTaskWithDate.setOnClickListener(
                v -> showTaskForm(null)
        );
    }


    // =====================================
    // MENU DE GESTION DES TÂCHES
    // =====================================

    private void showTaskOptions(Task task) {

        String[] options = {

                "Changer le statut",
                "Modifier la tâche",
                "Supprimer la tâche"
        };

        new AlertDialog.Builder(this)

                .setTitle(task.getTitle())

                .setItems(options, (dialog, which) -> {

                    switch (which) {

                        case 0:

                            showStatusDialog(task);
                            break;

                        case 1:

                            showTaskForm(task);
                            break;

                        case 2:

                            showDeleteDialog(task);
                            break;
                    }
                })

                .setNegativeButton("Annuler", null)

                .show();
    }


    // =====================================
    // FORMULAIRE AJOUT ET MODIFICATION
    // =====================================

    private void showTaskForm(Task existingTask) {

        boolean isEditing = existingTask != null;

        LinearLayout layout = new LinearLayout(this);

        layout.setOrientation(LinearLayout.VERTICAL);

        layout.setPadding(
                dp(20),
                dp(10),
                dp(20),
                dp(10)
        );

        // Titre

        addLabel(layout, "Titre de la tâche");

        EditText editTitle = new EditText(this);

        editTitle.setHint("Ex : Créer la page Login");

        editTitle.setSingleLine(true);

        layout.addView(editTitle);

        // Priorité

        addLabel(layout, "Priorité");

        Spinner spinnerPriority = new Spinner(this);

        configureSpinner(spinnerPriority, PRIORITIES);

        spinnerPriority.setSelection(1);

        layout.addView(spinnerPriority);

        // Statut

        addLabel(layout, "Statut");

        Spinner spinnerStatus = new Spinner(this);

        configureSpinner(spinnerStatus, STATUSES);

        spinnerStatus.setSelection(0);

        layout.addView(spinnerStatus);

        // Date d'échéance

        addLabel(layout, "Date d'échéance");

        Button btnChooseDate = new Button(this);

        btnChooseDate.setText("Choisir une date");

        layout.addView(btnChooseDate);

        final String[] selectedDate = {""};

        Calendar calendar = Calendar.getInstance();

        // Préremplir les données en modification

        if (isEditing) {

            editTitle.setText(
                    existingTask.getTitle()
            );

            int priorityIndex = Arrays.asList(PRIORITIES)
                    .indexOf(existingTask.getPriority());

            spinnerPriority.setSelection(
                    priorityIndex >= 0 ? priorityIndex : 1
            );

            int statusIndex = Arrays.asList(STATUSES)
                    .indexOf(existingTask.getStatus());

            spinnerStatus.setSelection(
                    statusIndex >= 0 ? statusIndex : 0
            );

            selectedDate[0] = existingTask.getDueDate();

            btnChooseDate.setText(selectedDate[0]);

            try {

                String[] parts = selectedDate[0].split("/");

                calendar.set(
                        Integer.parseInt(parts[2]),
                        Integer.parseInt(parts[1]) - 1,
                        Integer.parseInt(parts[0])
                );

            } catch (Exception e) {

                calendar = Calendar.getInstance();
            }
        }

        // DatePicker

        final Calendar dateCalendar = calendar;

        btnChooseDate.setOnClickListener(v -> {

            DatePickerDialog picker =
                    new DatePickerDialog(
                            TasksActivity.this,

                            (view, year, month, day) -> {

                                selectedDate[0] =
                                        String.format(
                                                Locale.FRANCE,
                                                "%02d/%02d/%04d",
                                                day,
                                                month + 1,
                                                year
                                        );

                                dateCalendar.set(
                                        year,
                                        month,
                                        day
                                );

                                btnChooseDate.setText(
                                        selectedDate[0]
                                );
                            },

                            dateCalendar.get(Calendar.YEAR),

                            dateCalendar.get(Calendar.MONTH),

                            dateCalendar.get(Calendar.DAY_OF_MONTH)
                    );

            picker.show();
        });

        ScrollView scrollView = new ScrollView(this);

        scrollView.addView(layout);

        // Boîte de dialogue

        AlertDialog dialog =
                new AlertDialog.Builder(this)

                        .setTitle(
                                isEditing
                                        ? "Modifier la tâche"
                                        : "Nouvelle tâche"
                        )

                        .setView(scrollView)

                        .setPositiveButton(
                                "Enregistrer",
                                null
                        )

                        .setNegativeButton(
                                "Annuler",
                                null
                        )

                        .create();

        dialog.show();

        // Enregistrer

        dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
        ).setOnClickListener(v -> {

            String title = editTitle
                    .getText()
                    .toString()
                    .trim();

            String priority = spinnerPriority
                    .getSelectedItem()
                    .toString();

            String status = spinnerStatus
                    .getSelectedItem()
                    .toString();

            String dueDate = selectedDate[0];

            // Validation du titre

            if (title.isEmpty()) {

                editTitle.setError(
                        "Veuillez saisir un titre"
                );

                editTitle.requestFocus();

                return;
            }

            // Validation de la date

            if (dueDate.isEmpty()) {

                Toast.makeText(
                        this,
                        "Veuillez choisir une date",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            if (isEditing) {

                // Modifier la tâche sans changer son ID

                existingTask.setTitle(title);

                existingTask.setStatus(status);

                existingTask.setPriority(priority);

                existingTask.setDueDate(dueDate);

            } else {

                // Nouvelle tâche avec un nouvel UUID

                Task newTask = new Task(
                        title,
                        status,
                        priority,
                        dueDate
                );

                allTasks.add(newTask);
            }

            // Sauvegarder

            saveTasks();

            refreshTasks();

            dialog.dismiss();

            Toast.makeText(
                    this,

                    isEditing
                            ? "Tâche modifiée avec succès"
                            : "Tâche ajoutée avec succès",

                    Toast.LENGTH_SHORT

            ).show();
        });
    }


    // =====================================
    // SUPPRIMER UNE TÂCHE
    // =====================================

    private void showDeleteDialog(Task task) {

        new AlertDialog.Builder(this)

                .setTitle("Supprimer la tâche")

                .setMessage(
                        "Voulez-vous vraiment supprimer :\n\n"
                                + task.getTitle()
                                + " ?"
                )

                .setPositiveButton(
                        "Supprimer",

                        (dialog, which) -> {

                            allTasks.remove(task);

                            saveTasks();

                            refreshTasks();

                            Toast.makeText(
                                    this,
                                    "Tâche supprimée",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                )

                .setNegativeButton(
                        "Annuler",
                        null
                )

                .show();
    }


    // =====================================
    // CHANGER LE STATUT
    // =====================================

    private void showStatusDialog(Task task) {

        int currentStatus = Arrays.asList(STATUSES)
                .indexOf(task.getStatus());

        new AlertDialog.Builder(this)

                .setTitle("Changer le statut")

                .setSingleChoiceItems(
                        STATUSES,

                        currentStatus,

                        (dialog, which) -> {

                            task.setStatus(STATUSES[which]);

                            saveTasks();

                            refreshTasks();

                            dialog.dismiss();

                            Toast.makeText(
                                    this,
                                    "Statut modifié : "
                                            + task.getStatus(),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                )

                .setNegativeButton("Annuler", null)

                .show();
    }


    // =====================================
    // ACTUALISER LA LISTE
    // =====================================

    private void refreshTasks() {

        spinnerFilter.setSelection(0);

        filterTasks("TOUS");
    }


    // =====================================
    // FILTRER LES TÂCHES
    // =====================================

    private void filterTasks(String status) {

        displayedTasks.clear();

        if ("TOUS".equals(status)) {

            displayedTasks.addAll(allTasks);

        } else {

            for (Task task : allTasks) {

                if (status.equalsIgnoreCase(
                        task.getStatus()
                )) {

                    displayedTasks.add(task);
                }
            }
        }

        taskAdapter.notifyDataSetChanged();

        listViewTasks.invalidateViews();
    }


    // =====================================
    // CONFIGURATION SPINNER
    // =====================================

    private void configureSpinner(
            Spinner spinner,
            String[] values
    ) {

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        values
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);
    }


    // =====================================
    // AJOUTER UN LABEL
    // =====================================

    private void addLabel(
            LinearLayout layout,
            String title
    ) {

        TextView label = new TextView(this);

        label.setText(title);

        label.setPadding(
                0,
                dp(12),
                0,
                dp(4)
        );

        layout.addView(label);
    }


    // =====================================
    // CONVERSION DP
    // =====================================

    private int dp(int value) {

        return Math.round(
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }


    // =====================================
    // INITIALISER LES TÂCHES FICTIVES
    // =====================================

    private void initMockTasks() {

        allTasks = new ArrayList<>();

        if ("1. Refonte Application Mobile"
                .equals(projectName)) {

            allTasks.add(new Task(
                    "Concevoir la maquette",
                    "DONE",
                    "HIGH",
                    "15/12/2026"
            ));

            allTasks.add(new Task(
                    "Créer les interfaces XML",
                    "DOING",
                    "HIGH",
                    "20/12/2026"
            ));

            allTasks.add(new Task(
                    "Tester l'application",
                    "TODO",
                    "MEDIUM",
                    "25/12/2026"
            ));

        } else if ("2. Migration Cloud & Serveurs"
                .equals(projectName)) {

            allTasks.add(new Task(
                    "Configurer le serveur",
                    "TODO",
                    "HIGH",
                    "18/12/2026"
            ));

            allTasks.add(new Task(
                    "Migrer les données",
                    "DOING",
                    "MEDIUM",
                    "22/12/2026"
            ));

        } else if ("3. Intégration Moteur IA"
                .equals(projectName)) {

            allTasks.add(new Task(
                    "Préparer les données",
                    "DONE",
                    "HIGH",
                    "15/12/2026"
            ));

            allTasks.add(new Task(
                    "Intégrer le modèle IA",
                    "TODO",
                    "HIGH",
                    "28/12/2026"
            ));
        }
    }


    // =====================================
    // SAUVEGARDER LES TÂCHES AVEC UUID
    // =====================================

    private void saveTasks() {

        try {

            JSONArray tasksArray = new JSONArray();

            for (Task task : allTasks) {

                JSONObject object = new JSONObject();

                // Sauvegarder l'identifiant unique

                object.put("id", task.getId());

                object.put("title", task.getTitle());

                object.put("status", task.getStatus());

                object.put("priority", task.getPriority());

                object.put("dueDate", task.getDueDate());

                tasksArray.put(object);
            }

            taskPreferences.edit()

                    .putString(
                            "tasks_" + projectName,
                            tasksArray.toString()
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
    // CHARGER LES TÂCHES AVEC UUID
    // =====================================

    private void loadTasks() {

        String savedData = taskPreferences.getString(
                "tasks_" + projectName,
                null
        );

        if (savedData == null) {

            initMockTasks();

            saveTasks();

            return;
        }

        allTasks = new ArrayList<>();

        boolean migrationNeeded = false;

        try {

            JSONArray tasksArray =
                    new JSONArray(savedData);

            for (int i = 0; i < tasksArray.length(); i++) {

                JSONObject object =
                        tasksArray.getJSONObject(i);

                // Récupérer l'ancien ID

                String taskId = object.optString(
                        "id",
                        ""
                );

                // Ajouter un UUID aux anciennes tâches

                if (taskId.trim().isEmpty()) {

                    taskId = UUID.randomUUID().toString();

                    migrationNeeded = true;
                }

                // Recréer la tâche avec le même ID

                Task task = new Task(

                        taskId,

                        object.getString("title"),

                        object.getString("status"),

                        object.getString("priority"),

                        object.getString("dueDate")
                );

                allTasks.add(task);
            }

            // Sauvegarder les nouveaux ID
            // des anciennes tâches

            if (migrationNeeded) {

                saveTasks();
            }

        } catch (JSONException e) {

            Toast.makeText(
                    this,
                    "Erreur de chargement des tâches",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
    // Importation depuis API REST
    private void importTasks() {

        progressImport.setVisibility(View.VISIBLE);
        btnImportTasks.setEnabled(false);

        executor.execute(() -> {

            try {

                ArrayList<Task> importedTasks = ApiService.getTasks();

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) return;

                    progressImport.setVisibility(View.GONE);
                    btnImportTasks.setEnabled(true);

                    showImportDialog(importedTasks);
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) return;

                    progressImport.setVisibility(View.GONE);
                    btnImportTasks.setEnabled(true);

                    Toast.makeText(this,
                            "Erreur de connexion Internet",
                            Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    // Sélection des tâches à importer
    private void showImportDialog(ArrayList<Task> importedTasks) {

        String[] titles = new String[importedTasks.size()];
        boolean[] selected = new boolean[importedTasks.size()];

        for (int i = 0; i < importedTasks.size(); i++) {
            titles[i] = importedTasks.get(i).getTitle();
        }

        new AlertDialog.Builder(this)
                .setTitle("Importer des tâches")
                .setMultiChoiceItems(titles, selected,
                        (dialog, which, checked) ->
                                selected[which] = checked)

                .setPositiveButton("Importer", (dialog, which) -> {

                    int count = 0;

                    for (int i = 0; i < importedTasks.size(); i++) {

                        if (selected[i]) {

                            Task task = importedTasks.get(i);

                            if (!taskExists(task.getTitle())) {
                                allTasks.add(task);
                                count++;
                            }
                        }
                    }

                    if (count > 0) {

                        saveTasks();

                        spinnerFilter.setSelection(0);

                        displayedTasks.clear();
                        displayedTasks.addAll(allTasks);

                        taskAdapter.notifyDataSetChanged();

                        listViewTasks.smoothScrollToPosition(
                                displayedTasks.size() - 1
                        );
                    }

                    Toast.makeText(this,
                            count + " tâche(s) importée(s)",
                            Toast.LENGTH_SHORT).show();
                })

                .setNegativeButton("Annuler", null)
                .show();
    }

    // Vérification des doublons
    private boolean taskExists(String title) {

        for (Task task : allTasks) {

            if (task.getTitle().equalsIgnoreCase(title)) {
                return true;
            }
        }

        return false;
    }

    // Libération du thread
    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
