
package com.example.taskflow;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.app.DatePickerDialog;
import android.os.Build;
import android.content.pm.PackageManager;
import android.net.Uri;
import java.util.Calendar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import android.content.Intent;
import android.view.Menu;

public class TaskDetailActivity extends AppCompatActivity {

    private TextView tvTaskTitle;
    private TextView tvTaskStatus;
    private TextView tvTaskPriority;
    private TextView tvTaskDate;
    private TextView tvEmptyComments;

    private EditText editComment;
    private Button btnAddComment;
    private ListView listViewComments;

    private ArrayList<String> comments;
    private ArrayAdapter<String> commentsAdapter;

    private SharedPreferences commentPreferences;

    private String taskId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_detail);

        // 1. Toolbar et bouton retour

        Toolbar toolbar = findViewById(
                R.id.toolbarTaskDetail
        );

        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {

            getSupportActionBar()
                    .setDisplayHomeAsUpEnabled(true);

            getSupportActionBar()
                    .setTitle("Détails de la tâche");
        }

        toolbar.setNavigationOnClickListener(v -> finish());

        // 2. Initialiser les composants XML

        tvTaskTitle = findViewById(R.id.tvTaskTitle);

        tvTaskStatus = findViewById(R.id.tvTaskStatus);

        tvTaskPriority = findViewById(R.id.tvTaskPriority);

        tvTaskDate = findViewById(R.id.tvTaskDate);

        tvEmptyComments = findViewById(
                R.id.tvEmptyComments
        );

        editComment = findViewById(R.id.editComment);

        btnAddComment = findViewById(R.id.btnAddComment);

        listViewComments = findViewById(
                R.id.listViewComments
        );

        // 3. Récupérer les données de la tâche

        taskId = getIntent().getStringExtra("TASK_ID");

        String title = getIntent()
                .getStringExtra("TASK_TITLE");

        String status = getIntent()
                .getStringExtra("TASK_STATUS");

        String priority = getIntent()
                .getStringExtra("TASK_PRIORITY");

        String dueDate = getIntent()
                .getStringExtra("TASK_DATE");

        // Vérifier l'identifiant de la tâche

        if (taskId == null || taskId.trim().isEmpty()) {

            Toast.makeText(
                    this,
                    "Identifiant de tâche introuvable",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        // 4. Afficher les informations

        tvTaskTitle.setText(title);

        tvTaskStatus.setText(
                "Statut : " + status
        );

        tvTaskPriority.setText(
                "Priorité : " + priority
        );

        tvTaskDate.setText(
                "Échéance : " + dueDate
        );

        // 5. Couleur du statut

        if ("TODO".equals(status)) {

            tvTaskStatus.setTextColor(0xFF64748B);

        } else if ("DOING".equals(status)) {

            tvTaskStatus.setTextColor(0xFFD97706);

        } else if ("DONE".equals(status)) {

            tvTaskStatus.setTextColor(0xFF16A34A);
        }

        // 6. Initialiser SharedPreferences

        commentPreferences = getSharedPreferences(
                "TaskFlowComments",
                MODE_PRIVATE
        );

        comments = new ArrayList<>();

        // Charger les commentaires sauvegardés

        loadComments();

        // 7. Configurer la liste des commentaires

        commentsAdapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_list_item_1,
                comments
        ) {

            @Override
            public View getView(
                    int position,
                    View convertView,
                    ViewGroup parent
            ) {

                View view = super.getView(
                        position,
                        convertView,
                        parent
                );

                TextView textView = view.findViewById(
                        android.R.id.text1
                );

                textView.setTextColor(0xFF222222);
                textView.setTextSize(15);

                return view;
            }
        };

        listViewComments.setAdapter(commentsAdapter);

        updateEmptyMessage();

        // 8. Ajouter un commentaire

        btnAddComment.setOnClickListener(
                v -> addComment()
        );

        // 9. Appui long pour supprimer un commentaire

        listViewComments.setOnItemLongClickListener(
                (parent, view, position, id) -> {

                    showDeleteCommentDialog(position);

                    return true;
                }
        );
    }


    // =====================================
    // AJOUTER UN COMMENTAIRE
    // =====================================

    private void addComment() {

        String comment = editComment
                .getText()
                .toString()
                .trim();

        // Vérifier que le commentaire n'est pas vide

        if (comment.isEmpty()) {

            editComment.setError(
                    "Veuillez écrire un commentaire"
            );

            editComment.requestFocus();

            return;
        }

        // Ajouter le commentaire à la liste

        comments.add(comment);

        // Sauvegarder les commentaires

        saveComments();

        // Actualiser la liste

        commentsAdapter.notifyDataSetChanged();

        // Vider le champ de saisie

        editComment.setText("");

        // Actualiser le message vide

        updateEmptyMessage();

        // Afficher le dernier commentaire

        listViewComments.smoothScrollToPosition(
                comments.size() - 1
        );

        Toast.makeText(
                this,
                "Commentaire ajouté",
                Toast.LENGTH_SHORT
        ).show();
    }


    // =====================================
    // SUPPRIMER UN COMMENTAIRE
    // =====================================

    private void showDeleteCommentDialog(int position) {

        if (position < 0 || position >= comments.size()) {
            return;
        }

        new AlertDialog.Builder(this)

                .setTitle("Supprimer le commentaire")

                .setMessage(
                        "Voulez-vous vraiment supprimer ce commentaire ?"
                )

                .setPositiveButton(
                        "Supprimer",
                        (dialog, which) -> {

                            comments.remove(position);

                            // Sauvegarder après suppression

                            saveComments();

                            // Actualiser la liste

                            commentsAdapter
                                    .notifyDataSetChanged();

                            updateEmptyMessage();

                            Toast.makeText(
                                    this,
                                    "Commentaire supprimé",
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
    // SAUVEGARDER LES COMMENTAIRES
    // =====================================

    private void saveComments() {

        JSONArray commentsArray = new JSONArray();

        for (String comment : comments) {

            commentsArray.put(comment);
        }

        commentPreferences.edit()

                .putString(
                        "comments_" + taskId,
                        commentsArray.toString()
                )

                .apply();
    }


    // =====================================
    // CHARGER LES COMMENTAIRES
    // =====================================

    private void loadComments() {

        String savedData = commentPreferences.getString(
                "comments_" + taskId,
                "[]"
        );

        comments.clear();

        try {

            JSONArray commentsArray =
                    new JSONArray(savedData);

            for (int i = 0; i < commentsArray.length(); i++) {

                comments.add(
                        commentsArray.getString(i)
                );
            }

        } catch (JSONException e) {

            Toast.makeText(
                    this,
                    "Erreur de chargement des commentaires",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }


    // =====================================
    // MESSAGE SI AUCUN COMMENTAIRE
    // =====================================

    private void updateEmptyMessage() {

        if (comments.isEmpty()) {

            tvEmptyComments.setVisibility(View.VISIBLE);

        } else {

            tvEmptyComments.setVisibility(View.GONE);
        }
    }


    // Ajouter le menu de partage
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {

        menu.add("Partager la tâche")
                .setOnMenuItemClickListener(item -> {
                    shareTask();
                    return true;
                });

        menu.add("Programmer un rappel")
                .setOnMenuItemClickListener(item -> {
                    checkNotificationPermission(false);
                    return true;
                });

        menu.add("Tester la notification")
                .setOnMenuItemClickListener(item -> {
                    checkNotificationPermission(true);
                    return true;
                });

        return true;
    }

    // Partager une tâche avec une autre application
    private void shareTask() {

        String message = "TaskFlow\n\n"
                + "Tâche : " + tvTaskTitle.getText() + "\n"
                + tvTaskStatus.getText() + "\n"
                + tvTaskPriority.getText() + "\n"
                + tvTaskDate.getText();

        Intent intent = new Intent(Intent.ACTION_SEND);

        intent.setType("text/plain");

        intent.putExtra(Intent.EXTRA_TEXT, message);

        startActivity(Intent.createChooser(
                intent,
                "Partager la tâche via"
        ));
    }
    private boolean testNotification;

    private void checkNotificationPermission(boolean test) {

        testNotification = test;

        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(
                        android.Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{
                            android.Manifest.permission.POST_NOTIFICATIONS
                    },
                    101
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
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults
        );

        if (requestCode == 101) {

            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                if (testNotification) {
                    sendTestNotification();
                } else {
                    scheduleReminder();
                }

            } else {
                Toast.makeText(this,
                        "Permission refusée",
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    private Intent createReminderIntent() {

        Intent intent = new Intent(this, ReminderReceiver.class);

        intent.putExtra("TASK_TITLE",
                tvTaskTitle.getText().toString());

        intent.putExtra("TASK_ID", taskId);

        intent.setData(Uri.parse("taskflow://reminder/" + taskId));

        return intent;
    }

    private void sendTestNotification() {

        sendBroadcast(createReminderIntent());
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

                if (calendar.getTimeInMillis()
                        <= System.currentTimeMillis()) {

                    Toast.makeText(this,
                            "Choisissez une date future",
                            Toast.LENGTH_SHORT).show();

                    return;
                }

                PendingIntent pendingIntent =
                        PendingIntent.getBroadcast(
                                this,
                                0,
                                createReminderIntent(),
                                PendingIntent.FLAG_UPDATE_CURRENT |
                                        PendingIntent.FLAG_IMMUTABLE
                        );

                AlarmManager alarmManager =
                        (AlarmManager) getSystemService(ALARM_SERVICE);

                if (alarmManager != null) {

                    alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            calendar.getTimeInMillis(),
                            pendingIntent
                    );

                    Toast.makeText(this,
                            "Rappel programmé avec succès",
                            Toast.LENGTH_SHORT).show();
                }

            }, calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE), true).show();

        }, calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }
}
