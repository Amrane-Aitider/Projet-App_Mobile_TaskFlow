package com.example.taskflow;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class TasksActivity extends AppCompatActivity {

    // Valeurs techniques stockées dans SQLite et libellés français affichés à l'utilisateur
    private static final String[] FILTER_LABELS = {
            "Toutes les tâches",
            "À faire (TODO)",
            "En cours (DOING)",
            "Terminées (DONE)"
    };
    private static final String[] FILTER_VALUES = {"ALL", "TODO", "DOING", "DONE"};

    private static final String[] PRIORITY_LABELS = {
            "Basse (LOW)",
            "Moyenne (MEDIUM)",
            "Haute (HIGH)"
    };
    private static final String[] PRIORITY_VALUES = {"LOW", "MEDIUM", "HIGH"};

    private TextView tvCurrentProject;
    private TextView tvEmptyTasks;
    private Spinner spinnerFilter;
    private ListView listViewTasks;
    private Button btnAddTaskWithDate;

    private ArrayList<Task> allTasks;
    private ArrayList<Task> displayedTasks;
    private ArrayAdapter<Task> taskAdapter;

    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private int currentUserId;
    private int projectId;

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

        setContentView(R.layout.activity_tasks);

        // 1. Toolbar avec flèche de retour
        Toolbar toolbar = findViewById(R.id.toolbarTasks);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // 2. Afficher le nom du projet
        String projectName = getIntent().getStringExtra("PROJECT_NAME");
        tvCurrentProject = findViewById(R.id.tvCurrentProject);
        tvCurrentProject.setText(projectName != null ? projectName : project.getName());

        // 3. Configurer la ListView et le message vide
        listViewTasks = findViewById(R.id.listViewTasks);
        tvEmptyTasks = findViewById(R.id.tvEmptyTasks);
        listViewTasks.setEmptyView(tvEmptyTasks);

        allTasks = new ArrayList<>();
        displayedTasks = new ArrayList<>();
        taskAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayedTasks);
        listViewTasks.setAdapter(taskAdapter);

        // 4. Configurer le Spinner de filtrage avec libellés français
        spinnerFilter = findViewById(R.id.spinnerFilter);
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                FILTER_LABELS
        );
        spinnerFilter.setAdapter(spinnerAdapter);

        spinnerFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                filterTasks(FILTER_VALUES[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // 5. Clic court sur une tâche -> ouverture de TaskDetailActivity avec TASK_ID
        listViewTasks.setOnItemClickListener((parent, view, position, id) -> {
            Task selectedTask = displayedTasks.get(position);
            Intent intent = new Intent(TasksActivity.this, TaskDetailActivity.class);
            intent.putExtra("TASK_ID", selectedTask.getId());
            startActivity(intent);
        });

        // 6. Appui long sur une tâche -> suppression avec confirmation
        listViewTasks.setOnItemLongClickListener((parent, view, position, id) -> {
            Task selectedTask = displayedTasks.get(position);
            confirmDeleteTask(selectedTask);
            return true;
        });

        // 7. Bouton d'ajout d'une nouvelle tâche
        btnAddTaskWithDate = findViewById(R.id.btnAddTaskWithDate);
        btnAddTaskWithDate.setOnClickListener(v -> showCreateTaskDialog());

        loadTasksFromDatabase();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!sessionManager.isLoggedIn()) {
            redirectToLogin();
            return;
        }
        // Actualisation automatique après retour depuis TaskDetailActivity
        loadTasksFromDatabase();
    }

    /**
     * Charge les tâches du projet depuis SQLite et réapplique le filtre actif.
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

    /**
     * Affiche le formulaire complet de création d'une tâche (titre, description, priorité, date limite).
     */
    private void showCreateTaskDialog() {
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
        spinnerPriority.setSelection(1); // MEDIUM par défaut

        // Date sélectionnée stockée dans un tableau d'un élément pour la lambda
        final String[] selectedDate = {""};
        btnPickDueDate.setOnClickListener(v -> showDatePicker(date -> {
            selectedDate[0] = date;
            btnPickDueDate.setText("Échéance : " + date);
        }));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Nouvelle tâche")
                .setView(dialogView)
                .setPositiveButton("Ajouter", null)
                .setNegativeButton("Annuler", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button btnPositive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnPositive.setOnClickListener(v -> {
                String title = etTitle.getText().toString().trim();
                String description = etDescription.getText().toString().trim();

                if (title.isEmpty()) {
                    etTitle.setError("Le titre de la tâche est obligatoire");
                    etTitle.requestFocus();
                    return;
                }

                int priorityPos = spinnerPriority.getSelectedItemPosition();
                String priority = (priorityPos >= 0 && priorityPos < PRIORITY_VALUES.length)
                        ? PRIORITY_VALUES[priorityPos]
                        : "MEDIUM";

                // Statut initial fixé à TODO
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
                    Toast.makeText(this, "Erreur lors de l'ajout de la tâche", Toast.LENGTH_SHORT).show();
                }
            });
        });

        dialog.show();
    }

    private interface OnDateSelectedListener {
        void onDateSelected(String formattedDate);
    }

    private void showDatePicker(OnDateSelectedListener listener) {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    String chosenDate = String.format(
                            Locale.getDefault(),
                            "%02d/%02d/%04d",
                            selectedDay,
                            selectedMonth + 1,
                            selectedYear
                    );
                    listener.onDateSelected(chosenDate);
                },
                year,
                month,
                day
        );
        datePickerDialog.show();
    }

    /**
     * Demande confirmation avant de supprimer une tâche de SQLite.
     */
    private void confirmDeleteTask(Task task) {
        new AlertDialog.Builder(this)
                .setTitle("Supprimer la tâche")
                .setMessage("Voulez-vous vraiment supprimer \"" + task.getTitle() + "\" ?")
                .setPositiveButton("Supprimer", (dialog, which) -> {
                    boolean deleted = databaseHelper.deleteTask(task.getId(), currentUserId);
                    if (deleted) {
                        Toast.makeText(this, "Tâche supprimée", Toast.LENGTH_SHORT).show();
                        loadTasksFromDatabase();
                    } else {
                        Toast.makeText(this, "Erreur lors de la suppression", Toast.LENGTH_SHORT).show();
                    }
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
}
