package com.example.taskflow;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.appcompat.widget.Toolbar;

public class TaskDetailActivity extends AppCompatActivity {
    private static final String TAG = "TaskLifecycle";
    private TextView tvTitle, tvPriority, tvDate;
    private RadioGroup rgStatus;
    private RadioButton rbTodo, rbDoing, rbDone;
    private EditText etNotes;
    private Button btnSave;
    private ImageButton btnPopupMenu;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate() appelé");
        setContentView(R.layout.activity_task_detail);

        // 1. Toolbar avec bouton retour
        Toolbar toolbar = findViewById(R.id.toolbarDetail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // 2. Initialisation des composants graphiques
        tvTitle = findViewById(R.id.tvDetailTitle);
        tvPriority = findViewById(R.id.tvDetailPriority);
        tvDate = findViewById(R.id.tvDetailDate);
        rgStatus = findViewById(R.id.rgStatus);
        rbTodo = findViewById(R.id.rbTodo);
        rbDoing = findViewById(R.id.rbDoing);
        rbDone = findViewById(R.id.rbDone);
        etNotes = findViewById(R.id.etNotes);
        btnSave = findViewById(R.id.btnSave);
        btnPopupMenu = findViewById(R.id.btnPopupMenu);

        // 3. Réception des données avec getStringExtra()
        String title = getIntent().getStringExtra("TASK_TITLE");
        String status = getIntent().getStringExtra("TASK_STATUS");
        String priority = getIntent().getStringExtra("TASK_PRIORITY");
        String date = getIntent().getStringExtra("TASK_DATE");

        tvTitle.setText(title != null ? title : "Tâche sans titre");
        tvPriority.setText("Priorité : " + (priority != null ? priority : "MEDIUM"));
        tvDate.setText("Échéance : " + (date != null ? date : "N/A"));

        // Présélection du RadioButton correspondant au statut
        if ("DONE".equalsIgnoreCase(status)) {
            rbDone.setChecked(true);
        } else if ("DOING".equalsIgnoreCase(status)) {
            rbDoing.setChecked(true);
        } else {
            rbTodo.setChecked(true);
        }

        // 4. Intégration du PopupMenu (Exigence 5)
        btnPopupMenu.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(TaskDetailActivity.this, btnPopupMenu);
            popup.getMenuInflater().inflate(R.menu.menu_task_detail, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_share) {
                    Toast.makeText(this, "Partage : " + tvTitle.getText(), Toast.LENGTH_SHORT).show();
                    return true;
                } else if (item.getItemId() == R.id.action_reset) {
                    rbTodo.setChecked(true);
                    etNotes.setText("");
                    Toast.makeText(this, "Statut réinitialisé à TODO", Toast.LENGTH_SHORT).show();
                    return true;
                }
                return false;
            });
            popup.show();
        });

        // 5. Enregistrement avec AlertDialog de confirmation (Exigence 5)
        btnSave.setOnClickListener(v -> {
            String newStatus = getSelectedStatus();

            new AlertDialog.Builder(this)
                    .setTitle("Confirmation")
                    .setMessage("Voulez-vous enregistrer le statut : " + newStatus + " ?")
                    .setPositiveButton("Oui", (dialog, which) -> {
                        // Renvoyer le résultat à TasksActivity
                        Intent resultIntent = new Intent();
                        resultIntent.putExtra("UPDATED_STATUS", newStatus);
                        setResult(RESULT_OK, resultIntent);
                        Toast.makeText(this, "Statut mis à jour !", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .setNegativeButton("Annuler", null)
                    .show();
        });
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

    // --- MANIPULATION DU CYCLE DE VIE (Exigence 6) ---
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