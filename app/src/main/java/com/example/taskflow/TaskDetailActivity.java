package com.example.taskflow;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.appcompat.widget.Toolbar;

import java.util.Calendar;
import java.util.Locale;

public class TaskDetailActivity extends AppCompatActivity {

    private static final String TAG = "TaskLifecycle";
    private static final String[] PRIORITY_LABELS = {
            "Basse (LOW)",
            "Moyenne (MEDIUM)",
            "Haute (HIGH)"
    };
    private static final String[] PRIORITY_VALUES = {"LOW", "MEDIUM", "HIGH"};

    private EditText etDetailTitle, etDetailDescription, etNotes;
    private Spinner spinnerDetailPriority;
    private TextView tvDetailDate;
    private RadioGroup rgStatus;
    private RadioButton rbTodo, rbDoing, rbDone;
    private Button btnSave;
    private ImageButton btnPopupMenu;

    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private int currentUserId;
    private Task currentTask;
    private String selectedDueDate = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate() appelé");

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            redirectToLogin();
            return;
        }
        currentUserId = sessionManager.getUserId();
        databaseHelper = new DatabaseHelper(this);

        // Récupération de la tâche réelle depuis SQLite via TASK_ID
        int taskId = getIntent().getIntExtra("TASK_ID", -1);
        currentTask = databaseHelper.getTaskById(taskId, currentUserId);
        if (currentTask == null) {
            Toast.makeText(this, "Cette tâche n'existe plus.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_task_detail);

        // 1. Toolbar avec bouton retour
        Toolbar toolbar = findViewById(R.id.toolbarDetail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // 2. Initialisation des composants graphiques
        etDetailTitle = findViewById(R.id.etDetailTitle);
        etDetailDescription = findViewById(R.id.etDetailDescription);
        spinnerDetailPriority = findViewById(R.id.spinnerDetailPriority);
        tvDetailDate = findViewById(R.id.tvDetailDate);
        rgStatus = findViewById(R.id.rgStatus);
        rbTodo = findViewById(R.id.rbTodo);
        rbDoing = findViewById(R.id.rbDoing);
        rbDone = findViewById(R.id.rbDone);
        etNotes = findViewById(R.id.etNotes);
        btnSave = findViewById(R.id.btnSave);
        btnPopupMenu = findViewById(R.id.btnPopupMenu);

        // 3. Remplissage des champs avec les données SQLite
        ArrayAdapter<String> priorityAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                PRIORITY_LABELS
        );
        spinnerDetailPriority.setAdapter(priorityAdapter);

        populateTaskFields();

        // Sélection de la date limite via DatePickerDialog
        tvDetailDate.setOnClickListener(v -> showDatePicker());

        // 4. Intégration du PopupMenu (Partager / Réinitialiser / Supprimer)
        btnPopupMenu.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(TaskDetailActivity.this, btnPopupMenu);
            popup.getMenuInflater().inflate(R.menu.menu_task_detail, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                int itemId = item.getItemId();
                if (itemId == R.id.action_share) {
                    Toast.makeText(this, "Partage : " + etDetailTitle.getText().toString().trim(), Toast.LENGTH_SHORT).show();
                    return true;
                } else if (itemId == R.id.action_reset) {
                    confirmResetTask();
                    return true;
                } else if (itemId == R.id.action_delete) {
                    confirmDeleteTask();
                    return true;
                }
                return false;
            });
            popup.show();
        });

        // 5. Enregistrement réel dans SQLite avec AlertDialog de confirmation
        btnSave.setOnClickListener(v -> saveTaskChanges());
    }

    private void populateTaskFields() {
        etDetailTitle.setText(currentTask.getTitle());
        etDetailDescription.setText(currentTask.getDescription());
        etNotes.setText(currentTask.getNotes());

        // Priorité
        int priorityIndex = 1; // MEDIUM par défaut
        for (int i = 0; i < PRIORITY_VALUES.length; i++) {
            if (PRIORITY_VALUES[i].equalsIgnoreCase(currentTask.getPriority())) {
                priorityIndex = i;
                break;
            }
        }
        spinnerDetailPriority.setSelection(priorityIndex);

        // Date limite
        selectedDueDate = currentTask.getDueDate() != null ? currentTask.getDueDate() : "";
        updateDueDateText();

        // Statut
        String status = currentTask.getStatus();
        if ("DONE".equalsIgnoreCase(status)) {
            rbDone.setChecked(true);
        } else if ("DOING".equalsIgnoreCase(status)) {
            rbDoing.setChecked(true);
        } else {
            rbTodo.setChecked(true);
        }
    }

    private void updateDueDateText() {
        if (selectedDueDate.isEmpty()) {
            tvDetailDate.setText("Échéance : Choisir une date");
        } else {
            tvDetailDate.setText("Échéance : " + selectedDueDate + " (modifier)");
        }
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    selectedDueDate = String.format(
                            Locale.getDefault(),
                            "%02d/%02d/%04d",
                            selectedDay,
                            selectedMonth + 1,
                            selectedYear
                    );
                    updateDueDateText();
                },
                year,
                month,
                day
        );
        datePickerDialog.show();
    }

    private void saveTaskChanges() {
        String newTitle = etDetailTitle.getText().toString().trim();
        if (newTitle.isEmpty()) {
            etDetailTitle.setError("Le titre est obligatoire");
            etDetailTitle.requestFocus();
            return;
        }

        String newStatus = getSelectedStatus();
        String newDescription = etDetailDescription.getText().toString().trim();
        String newNotes = etNotes.getText().toString().trim();
        int priorityPos = spinnerDetailPriority.getSelectedItemPosition();
        String newPriority = (priorityPos >= 0 && priorityPos < PRIORITY_VALUES.length)
                ? PRIORITY_VALUES[priorityPos]
                : "MEDIUM";

        new AlertDialog.Builder(this)
                .setTitle("Confirmation")
                .setMessage("Voulez-vous enregistrer les modifications (statut : " + newStatus + ") ?")
                .setPositiveButton("Oui", (dialog, which) -> {
                    // Vérification si la tâche existe toujours en base
                    if (databaseHelper.getTaskById(currentTask.getId(), currentUserId) == null) {
                        Toast.makeText(this, "Cette tâche n'existe plus.", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    currentTask.setTitle(newTitle);
                    currentTask.setDescription(newDescription);
                    currentTask.setPriority(newPriority);
                    currentTask.setDueDate(selectedDueDate);
                    currentTask.setStatus(newStatus);
                    currentTask.setNotes(newNotes);

                    boolean updated = databaseHelper.updateTask(currentTask, currentUserId);
                    if (updated) {
                        Toast.makeText(this, "Tâche mise à jour !", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Erreur lors de la mise à jour", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmResetTask() {
        new AlertDialog.Builder(this)
                .setTitle("Réinitialiser la tâche")
                .setMessage("Voulez-vous remettre le statut à TODO et effacer les notes ?")
                .setPositiveButton("Réinitialiser", (dialog, which) -> {
                    rbTodo.setChecked(true);
                    etNotes.setText("");
                    currentTask.setStatus("TODO");
                    currentTask.setNotes("");

                    boolean updated = databaseHelper.updateTask(currentTask, currentUserId);
                    if (updated) {
                        Toast.makeText(this, "Statut réinitialisé à TODO et notes effacées", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Erreur lors de la réinitialisation", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private void confirmDeleteTask() {
        new AlertDialog.Builder(this)
                .setTitle("Supprimer la tâche")
                .setMessage("Voulez-vous vraiment supprimer cette tâche ?")
                .setPositiveButton("Supprimer", (dialog, which) -> {
                    boolean deleted = databaseHelper.deleteTask(currentTask.getId(), currentUserId);
                    if (deleted) {
                        Toast.makeText(this, "Tâche supprimée", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Cette tâche n'existe plus.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    private String getSelectedStatus() {
        int checkedId = rgStatus.getCheckedRadioButtonId();
        if (checkedId == R.id.rbDone) {
            return "DONE";
        } else if (checkedId == R.id.rbDoing) {
            return "DOING";
        } else {
            return "TODO";
        }
    }

    private void redirectToLogin() {
        Intent intent = new Intent(TaskDetailActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // --- MANIPULATION DU CYCLE DE VIE ---
    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart() appelé");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume() appelé");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause() appelé");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop() appelé");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy() appelé");
    }
}
