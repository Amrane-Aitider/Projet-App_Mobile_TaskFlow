package com.example.taskflow;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TasksActivity extends AppCompatActivity {

    private static final String[] FILTER_LABELS = {
            "Toutes les tâches",
            "À faire (TODO)",
            "En cours (DOING)",
            "Terminées (DONE)"
    };
    private static final String[] FILTER_VALUES = {"ALL", "TODO", "DOING", "DONE"};

    private static final String[] PRIORITY_LABELS = {
            "Haute (HIGH)",
            "Moyenne (MEDIUM)",
            "Basse (LOW)"
    };
    private static final String[] PRIORITY_VALUES = {"HIGH", "MEDIUM", "LOW"};

    private static final String[] STATUS_LABELS = {
            "À faire (TODO)",
            "En cours (DOING)",
            "Terminée (DONE)"
    };
    private static final String[] STATUS_VALUES = {"TODO", "DOING", "DONE"};

    private TextView tvCurrentProject;
    private TextView tvEmptyTasks;
    private Spinner spinnerFilter;
    private ListView listViewTasks;
    private Button btnAddTaskWithDate;
    private Button btnImportTasks;
    private ProgressBar progressImport;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private ArrayList<Task> allTasks;
    private ArrayList<Task> displayedTasks;
    private ArrayAdapter<Task> taskAdapter;

    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private int currentUserId;
    private int projectId;
    private String projectName;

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

        projectId = getIntent().getIntExtra("PROJECT_ID", -1);
        Project project = databaseHelper.getProjectById(projectId, currentUserId);
        if (project == null) {
            Toast.makeText(this, "Projet introuvable ou accès refusé", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        projectName = getIntent().getStringExtra("PROJECT_NAME");
        if (projectName == null || projectName.trim().isEmpty()) {
            projectName = project.getName();
        }

        setContentView(R.layout.activity_tasks);

        // 1. Toolbar
        Toolbar toolbar = findViewById(R.id.toolbarTasks);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Mes tâches");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // 2. Afficher le nom du projet
        tvCurrentProject = findViewById(R.id.tvCurrentProject);
        tvCurrentProject.setText(projectName);

        // 3. Initialiser les composants
        listViewTasks = findViewById(R.id.listViewTasks);
        tvEmptyTasks = findViewById(R.id.tvEmptyTasks);
        listViewTasks.setEmptyView(tvEmptyTasks);

        spinnerFilter = findViewById(R.id.spinnerFilter);
        btnAddTaskWithDate = findViewById(R.id.btnAddTaskWithDate);
        btnAddTaskWithDate.setText("+ Ajouter une tâche");
        btnImportTasks = findViewById(R.id.btnImportTasks);
        progressImport = findViewById(R.id.progressImport);

        allTasks = new ArrayList<>();
        displayedTasks = new ArrayList<>();

        // 4. Adapter personnalisé (design Zakaria avec item_card.xml)
        taskAdapter = new ArrayAdapter<Task>(this, R.layout.item_card, displayedTasks) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                if (convertView == null) {
                    convertView = getLayoutInflater().inflate(R.layout.item_card, parent, false);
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

                    String dueText = (task.getDueDate() != null && !task.getDueDate().isEmpty())
                            ? task.getDueDate()
                            : "Non définie";

                    details.setText("Priorité : " + priority + "  |  Échéance : " + dueText);
                }

                return convertView;
            }
        };

        listViewTasks.setDivider(null);
        listViewTasks.setDividerHeight(0);
        listViewTasks.setBackgroundColor(Color.parseColor("#F1F5F9"));
        listViewTasks.setAdapter(taskAdapter);

        // 5. Configuration du filtre par statut
        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                FILTER_LABELS
        );
        spinnerFilter.setAdapter(filterAdapter);
        spinnerFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                filterTasks(FILTER_VALUES[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // 6. Clic simple -> ouvrir TaskDetailActivity avec TASK_ID (entier SQLite)
        listViewTasks.setOnItemClickListener((parent, view, position, id) -> {
            Task task = taskAdapter.getItem(position);
            if (task == null) {
                return;
            }
            Intent intent = new Intent(TasksActivity.this, TaskDetailActivity.class);
            intent.putExtra("TASK_ID", task.getId());
            intent.putExtra("PROJECT_NAME", projectName);
            startActivity(intent);
        });

        // 7. Appui long -> menu de gestion rapide (Statut / Modifier / Supprimer)
        listViewTasks.setOnItemLongClickListener((parent, view, position, id) -> {
            Task task = taskAdapter.getItem(position);
            if (task != null) {
                showTaskOptions(task);
            }
            return true;
        });

        // 8. Boutons Ajouter et Importer API
        btnAddTaskWithDate.setOnClickListener(v -> showTaskForm(null));
        btnImportTasks.setOnClickListener(v -> importTasks());

        loadTasksFromDatabase();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!sessionManager.isLoggedIn()) {
            redirectToLogin();
            return;
        }
        loadTasksFromDatabase();
    }

    /**
     * Charge les tâches du projet depuis SQLite et réapplique le filtre sélectionné.
     */
    private void loadTasksFromDatabase() {
        allTasks.clear();
        allTasks.addAll(databaseHelper.getTasksByProject(projectId, currentUserId));

        int selectedPosition = spinnerFilter.getSelectedItemPosition();
        String activeFilter = (selectedPosition >= 0 && selectedPosition < FILTER_VALUES.length)
                ? FILTER_VALUES[selectedPosition]
                : "ALL";
        filterTasks(activeFilter);
    }

    private void filterTasks(String statusFilter) {
        displayedTasks.clear();
        if ("ALL".equals(statusFilter)) {
            displayedTasks.addAll(allTasks);
        } else {
            for (Task t : allTasks) {
                if (t.getStatus().equalsIgnoreCase(statusFilter)) {
                    displayedTasks.add(t);
                }
            }
        }
        taskAdapter.notifyDataSetChanged();
    }

    // =====================================
    // MENU D'OPTIONS SUR UNE TÂCHE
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
                    if (which == 0) {
                        showStatusDialog(task);
                    } else if (which == 1) {
                        showTaskForm(task);
                    } else if (which == 2) {
                        confirmDeleteTask(task);
                    }
                })
                .show();
    }

    private void showStatusDialog(Task task) {
        int currentIndex = 0;
        for (int i = 0; i < STATUS_VALUES.length; i++) {
            if (STATUS_VALUES[i].equalsIgnoreCase(task.getStatus())) {
                currentIndex = i;
                break;
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Changer le statut")
                .setSingleChoiceItems(STATUS_LABELS, currentIndex, (dialog, which) -> {
                    task.setStatus(STATUS_VALUES[which]);
                    if (databaseHelper.updateTask(task, currentUserId)) {
                        loadTasksFromDatabase();
                        Toast.makeText(this, "Statut mis à jour !", Toast.LENGTH_SHORT).show();
                    }
                    dialog.dismiss();
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    // =====================================
    // CRÉER / MODIFIER UNE TÂCHE (SQLite)
    // =====================================

    private void showTaskForm(Task taskToEdit) {
        boolean isEdit = taskToEdit != null;
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_task, null);
        EditText etTitle = dialogView.findViewById(R.id.etTaskTitle);
        EditText etDescription = dialogView.findViewById(R.id.etTaskDescription);
        Spinner spinnerPriority = dialogView.findViewById(R.id.spinnerTaskPriority);
        Button btnPickDueDate = dialogView.findViewById(R.id.btnPickDueDate);

        ArrayAdapter<String> priorityAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                PRIORITY_LABELS
        );
        spinnerPriority.setAdapter(priorityAdapter);

        final String[] selectedDate = {""};
        if (isEdit) {
            etTitle.setText(taskToEdit.getTitle());
            etDescription.setText(taskToEdit.getDescription());
            selectedDate[0] = taskToEdit.getDueDate() != null ? taskToEdit.getDueDate() : "";
            if (!selectedDate[0].isEmpty()) {
                btnPickDueDate.setText("Échéance : " + selectedDate[0]);
            }
            for (int i = 0; i < PRIORITY_VALUES.length; i++) {
                if (PRIORITY_VALUES[i].equalsIgnoreCase(taskToEdit.getPriority())) {
                    spinnerPriority.setSelection(i);
                    break;
                }
            }
        } else {
            spinnerPriority.setSelection(1); // MEDIUM par défaut
        }

        btnPickDueDate.setOnClickListener(v -> showDatePicker(date -> {
            selectedDate[0] = date;
            btnPickDueDate.setText("Échéance : " + date);
        }));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isEdit ? "Modifier la tâche" : "Nouvelle tâche")
                .setView(dialogView)
                .setPositiveButton(isEdit ? "Enregistrer" : "Ajouter", null)
                .setNegativeButton("Annuler", null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String description = etDescription.getText().toString().trim();

            if (title.isEmpty()) {
                etTitle.setError("Le titre est obligatoire");
                etTitle.requestFocus();
                return;
            }

            int priorityPos = spinnerPriority.getSelectedItemPosition();
            String priority = (priorityPos >= 0 && priorityPos < PRIORITY_VALUES.length)
                    ? PRIORITY_VALUES[priorityPos]
                    : "MEDIUM";

            if (isEdit) {
                taskToEdit.setTitle(title);
                taskToEdit.setDescription(description);
                taskToEdit.setPriority(priority);
                taskToEdit.setDueDate(selectedDate[0]);
                if (databaseHelper.updateTask(taskToEdit, currentUserId)) {
                    Toast.makeText(this, "Tâche modifiée !", Toast.LENGTH_SHORT).show();
                    loadTasksFromDatabase();
                    dialog.dismiss();
                } else {
                    Toast.makeText(this, "Erreur lors de la modification", Toast.LENGTH_SHORT).show();
                }
            } else {
                Task newTask = new Task(
                        0,
                        projectId,
                        title,
                        description,
                        "TODO",
                        priority,
                        selectedDate[0],
                        ""
                );
                long insertedId = databaseHelper.insertTask(newTask, currentUserId);
                if (insertedId != -1) {
                    Toast.makeText(this, "Tâche ajoutée !", Toast.LENGTH_SHORT).show();
                    loadTasksFromDatabase();
                    dialog.dismiss();
                } else {
                    Toast.makeText(this, "Erreur lors de l'ajout", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private interface OnDateSelectedListener {
        void onDateSelected(String formattedDate);
    }

    private void showDatePicker(OnDateSelectedListener listener) {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    String formatted = String.format(
                            Locale.getDefault(),
                            "%02d/%02d/%04d",
                            dayOfMonth,
                            month + 1,
                            year
                    );
                    listener.onDateSelected(formatted);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    private void confirmDeleteTask(Task task) {
        new AlertDialog.Builder(this)
                .setTitle("Supprimer la tâche")
                .setMessage("Voulez-vous vraiment supprimer \"" + task.getTitle() + "\" ?")
                .setPositiveButton("Supprimer", (dialog, which) -> {
                    ReminderHelper.cancelReminder(this, task.getId());
                    if (databaseHelper.deleteTask(task.getId(), currentUserId)) {
                        Toast.makeText(this, "Tâche supprimée !", Toast.LENGTH_SHORT).show();
                        loadTasksFromDatabase();
                    } else {
                        Toast.makeText(this, "Erreur lors de la suppression", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    // =====================================
    // IMPORTATION API REST DANS SQLITE
    // =====================================

    private void importTasks() {
        progressImport.setVisibility(View.VISIBLE);
        btnImportTasks.setEnabled(false);

        executor.execute(() -> {
            try {
                ArrayList<Task> importedTasks = ApiService.getTasks();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    progressImport.setVisibility(View.GONE);
                    btnImportTasks.setEnabled(true);
                    showImportDialog(importedTasks);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    progressImport.setVisibility(View.GONE);
                    btnImportTasks.setEnabled(true);
                    Toast.makeText(this,
                            "Erreur de connexion Internet",
                            Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void showImportDialog(ArrayList<Task> importedTasks) {
        String[] titles = new String[importedTasks.size()];
        boolean[] selected = new boolean[importedTasks.size()];

        for (int i = 0; i < importedTasks.size(); i++) {
            titles[i] = importedTasks.get(i).getTitle();
        }

        new AlertDialog.Builder(this)
                .setTitle("Importer des tâches")
                .setMultiChoiceItems(titles, selected,
                        (dialog, which, checked) -> selected[which] = checked)
                .setPositiveButton("Importer", (dialog, which) -> {
                    int count = 0;
                    for (int i = 0; i < importedTasks.size(); i++) {
                        if (selected[i]) {
                            Task apiTask = importedTasks.get(i);
                            if (!databaseHelper.taskTitleExistsInProject(projectId, apiTask.getTitle(), currentUserId)) {
                                Task taskToInsert = new Task(
                                        0,
                                        projectId,
                                        apiTask.getTitle(),
                                        "Tâche importée depuis JSONPlaceholder",
                                        apiTask.getStatus(),
                                        apiTask.getPriority(),
                                        "",
                                        ""
                                );
                                if (databaseHelper.insertTask(taskToInsert, currentUserId) != -1) {
                                    count++;
                                }
                            }
                        }
                    }

                    if (count > 0) {
                        spinnerFilter.setSelection(0);
                        loadTasksFromDatabase();
                    }

                    Toast.makeText(this,
                            count + " tâche(s) importée(s)",
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void redirectToLogin() {
        Intent intent = new Intent(TasksActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
