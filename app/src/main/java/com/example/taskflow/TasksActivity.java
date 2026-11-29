package com.example.taskflow;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.ArrayList;
import java.util.Calendar;

public class TasksActivity extends AppCompatActivity {
    private TextView tvCurrentProject;
    private Spinner spinnerFilter;
    private ListView listViewTasks;
    private Button btnAddTaskWithDate;
    private ArrayList<Task> allTasks;
    private ArrayList<Task> displayedTasks;
    private ArrayAdapter<Task> taskAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tasks);

        // 1. Toolbar avec flèche de retour
        Toolbar toolbar = findViewById(R.id.toolbarTasks);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish()); // Gérer le retour

        // 2. Récupérer la donnée transmise avec getStringExtra()
        String projectName = getIntent().getStringExtra("PROJECT_NAME");
        tvCurrentProject = findViewById(R.id.tvCurrentProject);
        if (projectName != null) {
            tvCurrentProject.setText(projectName);
        }

        // 3. Initialiser les données fictives
        initMockTasks();

        // 4. Configurer la ListView
        listViewTasks = findViewById(R.id.listViewTasks);
        displayedTasks = new ArrayList<>(allTasks);
        taskAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayedTasks);
        listViewTasks.setAdapter(taskAdapter);

        // 5. Configurer le Spinner de filtrage (TOUS, TODO, DOING, DONE)
        spinnerFilter = findViewById(R.id.spinnerFilter);
        String[] filterOptions = {"TOUS", "TODO", "DOING", "DONE"};
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, filterOptions);
        spinnerFilter.setAdapter(spinnerAdapter);

        spinnerFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                filterTasks(filterOptions[position]);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // 6. Clic sur une tâche -> Intent vers TaskDetailActivity
        listViewTasks.setOnItemClickListener((parent, view, position, id) -> {
            Task selectedTask = displayedTasks.get(position);
            Intent intent = new Intent(TasksActivity.this, TaskDetailActivity.class);
            intent.putExtra("TASK_TITLE", selectedTask.getTitle());
            intent.putExtra("TASK_STATUS", selectedTask.getStatus());
            intent.putExtra("TASK_PRIORITY", selectedTask.getPriority());
            intent.putExtra("TASK_DATE", selectedTask.getDueDate());
            startActivity(intent);
        });

        // 7. Bouton DatePickerDialog (exigence 5 du cahier des charges)
        btnAddTaskWithDate = findViewById(R.id.btnAddTaskWithDate);
        btnAddTaskWithDate.setOnClickListener(v -> showDatePicker());
    }

    private void initMockTasks() {
        allTasks = new ArrayList<>();
        allTasks.add(new Task("Concevoir la maquette", "DONE", "HIGH", "15/10/2026"));
        allTasks.add(new Task("Créer les interfaces XML", "DOING", "HIGH", "20/10/2026"));
        allTasks.add(new Task("Ajouter les écouteurs d'événements", "TODO", "MEDIUM", "25/10/2026"));
        allTasks.add(new Task("Rédiger les tests", "TODO", "LOW", "30/10/2026"));
    }

    private void filterTasks(String status) {
        displayedTasks.clear();
        if (status.equals("TOUS")) {
            displayedTasks.addAll(allTasks);
        } else {
            for (Task t : allTasks) {
                if (t.getStatus().equalsIgnoreCase(status)) {
                    displayedTasks.add(t);
                }
            }
        }
        taskAdapter.notifyDataSetChanged();
    }
    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    String chosenDate = selectedDay + "/" + (selectedMonth + 1) + "/" + selectedYear;
                    // Ajouter une tâche fictive avec cette date
                    Task newTask = new Task("Nouvelle tâche", "TODO", "MEDIUM", chosenDate);
                    allTasks.add(newTask);
                    filterTasks(spinnerFilter.getSelectedItem().toString());
                    Toast.makeText(this, "Tâche ajoutée pour le : " + chosenDate, Toast.LENGTH_SHORT).show();
                }, year, month, day);

        datePickerDialog.show();
    }
}