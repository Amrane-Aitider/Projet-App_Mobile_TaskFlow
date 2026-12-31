package com.example.taskflow;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

/**
 * Récepteur de rappels de tâches programmés via AlarmManager.
 * Vérifie la session active et l'appartenance de la tâche à l'utilisateur connecté
 * avant d'afficher la notification.
 */
public class ReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "taskflow_reminders";

    @Override
    public void onReceive(Context context, Intent intent) {
        int taskId = intent.getIntExtra("TASK_ID", -1);
        if (taskId <= 0) {
            return;
        }

        // Vérifier qu'une session utilisateur est active pour ne pas divulguer les données d'un autre compte
        SessionManager sessionManager = new SessionManager(context);
        if (!sessionManager.isLoggedIn()) {
            return;
        }

        int currentUserId = sessionManager.getUserId();
        int targetUserId = intent.getIntExtra("USER_ID", -1);
        if (targetUserId != -1 && targetUserId != currentUserId) {
            return;
        }

        // Vérifier que la tâche existe toujours et appartient bien à l'utilisateur connecté
        DatabaseHelper databaseHelper = new DatabaseHelper(context);
        Task task = databaseHelper.getTaskById(taskId, currentUserId);
        if (task == null) {
            return;
        }

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Rappels des tâches",
                    NotificationManager.IMPORTANCE_HIGH
            );
            manager.createNotificationChannel(channel);
        }

        if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationCompat.Builder notification =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("TaskFlow - Rappel")
                        .setContentText("N'oubliez pas : " + task.getTitle())
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setAutoCancel(true);

        manager.notify("task_" + taskId, taskId, notification.build());
    }
}
