package com.example.taskflow;

import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class TaskDetailActivity extends AppCompatActivity {

    private static final String TAG = "TaskLifecycle";
    private static final int REQUEST_NOTIFICATION_PERMISSION = 101;

    private static final String[] PRIORITY_LABELS = {
            "Haute (HIGH)",
            "Moyenne (MEDIUM)",
            "Basse (LOW)"
    };
    private static final String[] PRIORITY_VALUES = {"HIGH", "MEDIUM", "LOW"};

    private EditText etTaskTitle, etTaskDescription, etNotes, editComment;
    private RadioGroup rgStatus;
    private RadioButton rbTodo, rbDoing, rbDone;
    private Spinner spinnerDetailPriority;
    private TextView tvTaskDate, tvEmptyComments;
    private Button btnSaveTask, btnAddComment;
    private ListView listViewComments;

    private ArrayList<Comment> comments;
    private ArrayAdapter<Comment> commentsAdapter;

    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private int currentUserId;
    private Task currentTask;
    private String selectedDueDate = "";
    private boolean testNotification;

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

        // Récupérer la tâche depuis SQLite grâce à son identifiant entier
        int taskId = getIntent().getIntExtra("TASK_ID", -1);
        currentTask = databaseHelper.getTaskById(taskId, currentUserId);
        if (currentTask == null) {
            Toast.makeText(this, "Cette tâche n'existe plus.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_task_detail);

        // 1. Toolbar et bouton retour
        Toolbar toolbar = findViewById(R.id.toolbarTaskDetail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Détails de la tâche");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // 2. Initialiser les composants XML
        etTaskTitle = findViewById(R.id.etTaskTitle);
        etTaskDescription = findViewById(R.id.etTaskDescription);
        rgStatus = findViewById(R.id.rgStatus);
        rbTodo = findViewById(R.id.rbTodo);
        rbDoing = findViewById(R.id.rbDoing);
        rbDone = findViewById(R.id.rbDone);
        spinnerDetailPriority = findViewById(R.id.spinnerDetailPriority);
        tvTaskDate = findViewById(R.id.tvTaskDate);
        etNotes = findViewById(R.id.etNotes);
        btnSaveTask = findViewById(R.id.btnSaveTask);

        tvEmptyComments = findViewById(R.id.tvEmptyComments);
        editComment = findViewById(R.id.editComment);
        btnAddComment = findViewById(R.id.btnAddComment);
        listViewComments = findViewById(R.id.listViewComments);

        // 3. Configurer la priorité et remplir les champs depuis SQLite
        ArrayAdapter<String> priorityAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                PRIORITY_LABELS
        );
        spinnerDetailPriority.setAdapter(priorityAdapter);

        populateTaskFields();

        tvTaskDate.setOnClickListener(v -> showDatePickerForTask());
        btnSaveTask.setOnClickListener(v -> saveTaskChanges());

        // 4. Configurer la liste des commentaires SQLite
        comments = new ArrayList<>();
        commentsAdapter = new ArrayAdapter<Comment>(
                this,
                android.R.layout.simple_list_item_1,
                comments
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView textView = view.findViewById(android.R.id.text1);
                textView.setTextColor(0xFF222222);
                textView.setTextSize(14);
                return view;
            }
        };
        listViewComments.setAdapter(commentsAdapter);
        loadComments();

        btnAddComment.setOnClickListener(v -> addComment());
        listViewComments.setOnItemLongClickListener((parent, view, position, id) -> {
            showDeleteCommentDialog(position);
            return true;
        });
    }

    private void populateTaskFields() {
        etTaskTitle.setText(currentTask.getTitle());
        etTaskDescription.setText(currentTask.getDescription());
        etNotes.setText(currentTask.getNotes());

        String status = currentTask.getStatus();
        if ("DONE".equalsIgnoreCase(status)) {
            rbDone.setChecked(true);
        } else if ("DOING".equalsIgnoreCase(status)) {
            rbDoing.setChecked(true);
        } else {
            rbTodo.setChecked(true);
        }

        int priorityIndex = 1; // MEDIUM par défaut
        for (int i = 0; i < PRIORITY_VALUES.length; i++) {
            if (PRIORITY_VALUES[i].equalsIgnoreCase(currentTask.getPriority())) {
                priorityIndex = i;
                break;
            }
        }
        spinnerDetailPriority.setSelection(priorityIndex);

        selectedDueDate = currentTask.getDueDate() != null ? currentTask.getDueDate() : "";
        updateDueDateText();
    }

    private void updateDueDateText() {
        if (selectedDueDate.isEmpty()) {
            tvTaskDate.setText("Échéance : Choisir une date");
        } else {
            tvTaskDate.setText("Échéance : " + selectedDueDate + " (modifier)");
        }
    }

    private void showDatePickerForTask() {
        Calendar calendar = Calendar.getInstance();
        new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDueDate = String.format(
                            Locale.getDefault(),
                            "%02d/%02d/%04d",
                            dayOfMonth,
                            month + 1,
                            year
                    );
                    updateDueDateText();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private String getSelectedStatus() {
        int checkedId = rgStatus.getCheckedRadioButtonId();
        if (checkedId == R.id.rbDone) {
            return "DONE";
        } else if (checkedId == R.id.rbDoing) {
            return "DOING";
        }
        return "TODO";
    }

    // =====================================
    // ENREGISTREMENT / RÉINITIALISATION / SUPPRESSION
    // =====================================

    private void saveTaskChanges() {
        String newTitle = etTaskTitle.getText().toString().trim();
        if (newTitle.isEmpty()) {
            etTaskTitle.setError("Le titre est obligatoire");
            etTaskTitle.requestFocus();
            return;
        }

        String newStatus = getSelectedStatus();
        String newDescription = etTaskDescription.getText().toString().trim();
        String newNotes = etNotes.getText().toString().trim();
        int priorityPos = spinnerDetailPriority.getSelectedItemPosition();
        String newPriority = (priorityPos >= 0 && priorityPos < PRIORITY_VALUES.length)
                ? PRIORITY_VALUES[priorityPos]
                : "MEDIUM";

        new AlertDialog.Builder(this)
                .setTitle("Confirmation")
                .setMessage("Voulez-vous enregistrer les modifications (statut : " + newStatus + ") ?")
                .setPositiveButton("Oui", (dialog, which) -> {
                    if (databaseHelper.getTaskById(currentTask.getId(), currentUserId) == null) {
                        Toast.makeText(this, "Cette tâche n'existe plus.", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    currentTask.setTitle(newTitle);
                    currentTask.setDescription(newDescription);
                    currentTask.setStatus(newStatus);
                    currentTask.setPriority(newPriority);
                    currentTask.setDueDate(selectedDueDate);
                    currentTask.setNotes(newNotes);

                    if (databaseHelper.updateTask(currentTask, currentUserId)) {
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

                    if (databaseHelper.updateTask(currentTask, currentUserId)) {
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
                    ReminderHelper.cancelReminder(this, currentTask.getId());
                    if (databaseHelper.deleteTask(currentTask.getId(), currentUserId)) {
                        Toast.makeText(this, "Tâche supprimée", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Cette tâche n'existe plus.", Toast.LENGTH_SHORT).show();
                    }
                    finish();
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    // =====================================
    // COMMENTAIRES SQLITE
    // =====================================

    private void loadComments() {
        comments.clear();
        comments.addAll(databaseHelper.getCommentsByTask(currentTask.getId(), currentUserId));
        commentsAdapter.notifyDataSetChanged();
        tvEmptyComments.setVisibility(comments.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void addComment() {
        String content = editComment.getText().toString().trim();
        if (content.isEmpty()) {
            editComment.setError("Veuillez écrire un commentaire");
            editComment.requestFocus();
            return;
        }

        long id = databaseHelper.insertComment(currentTask.getId(), content, currentUserId);
        if (id != -1) {
            editComment.setText("");
            loadComments();
            if (!comments.isEmpty()) {
                listViewComments.smoothScrollToPosition(comments.size() - 1);
            }
            Toast.makeText(this, "Commentaire ajouté", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Erreur lors de l'ajout du commentaire", Toast.LENGTH_SHORT).show();
        }
    }

    private void showDeleteCommentDialog(int position) {
        if (position < 0 || position >= comments.size()) {
            return;
        }
        Comment comment = comments.get(position);
        new AlertDialog.Builder(this)
                .setTitle("Supprimer le commentaire")
                .setMessage("Voulez-vous vraiment supprimer ce commentaire ?")
                .setPositiveButton("Supprimer", (dialog, which) -> {
                    if (databaseHelper.deleteComment(comment.getId(), currentUserId)) {
                        loadComments();
                        Toast.makeText(this, "Commentaire supprimé", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Erreur lors de la suppression", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    // =====================================
    // MENU D'OPTIONS : PARTAGE, NOTIFICATIONS, RÉINITIALISATION, SUPPRESSION
    // =====================================

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_task_detail, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_share) {
            shareTask();
            return true;
        } else if (itemId == R.id.action_schedule_reminder) {
            checkNotificationPermission(false);
            return true;
        } else if (itemId == R.id.action_test_notification) {
            checkNotificationPermission(true);
            return true;
        } else if (itemId == R.id.action_reset) {
            confirmResetTask();
            return true;
        } else if (itemId == R.id.action_delete) {
            confirmDeleteTask();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void shareTask() {
        String title = etTaskTitle.getText().toString().trim();
        String status = getSelectedStatus();
        int priorityPos = spinnerDetailPriority.getSelectedItemPosition();
        String priority = (priorityPos >= 0 && priorityPos < PRIORITY_VALUES.length)
                ? PRIORITY_VALUES[priorityPos]
                : "MEDIUM";
        String due = selectedDueDate.isEmpty() ? "Non définie" : selectedDueDate;

        String message = "TaskFlow\n\n"
                + "Tâche : " + title + "\n"
                + "Statut : " + status + "\n"
                + "Priorité : " + priority + "\n"
                + "Échéance : " + due;

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, message);
        startActivity(Intent.createChooser(intent, "Partager la tâche via"));
    }

    private void checkNotificationPermission(boolean test) {
        testNotification = test;
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_NOTIFICATION_PERMISSION
            );
            return;
        }
        if (test) {
            sendTestNotification();
        } else {
            scheduleReminder();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATION_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (testNotification) {
                    sendTestNotification();
                } else {
                    scheduleReminder();
                }
            } else {
                Toast.makeText(this, "Permission refusée", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void sendTestNotification() {
        String title = etTaskTitle.getText().toString().trim();
        Intent intent = ReminderHelper.createReminderIntent(
                this,
                currentTask.getId(),
                title,
                currentUserId
        );
        sendBroadcast(intent);
    }

    private void scheduleReminder() {
        Calendar calendar = Calendar.getInstance();

        new DatePickerDialog(this, (view, year, month, day) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, day);

            new TimePickerDialog(this, (timeView, hour, minute) -> {
                calendar.set(Calendar.HOUR_OF_DAY, hour);
                calendar.set(Calendar.MINUTE, minute);
                calendar.set(Calendar.SECOND, 0);
                calendar.set(Calendar.MILLISECOND, 0);

                if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                    Toast.makeText(this, "Choisissez une date future", Toast.LENGTH_SHORT).show();
                    return;
                }

                String title = etTaskTitle.getText().toString().trim();
                Intent intent = ReminderHelper.createReminderIntent(
                        this,
                        currentTask.getId(),
                        title,
                        currentUserId
                );

                PendingIntent pendingIntent = PendingIntent.getBroadcast(
                        this,
                        currentTask.getId(),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );

                AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
                if (alarmManager != null) {
                    alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            calendar.getTimeInMillis(),
                            pendingIntent
                    );
                    Toast.makeText(this, "Rappel programmé avec succès", Toast.LENGTH_SHORT).show();
                }
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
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
