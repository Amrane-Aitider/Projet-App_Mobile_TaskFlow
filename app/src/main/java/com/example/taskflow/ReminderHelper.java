package com.example.taskflow;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

/**
 * Utilitaire centralisé pour créer et annuler les rappels AlarmManager des tâches.
 */
public class ReminderHelper {

    /**
     * Construit l'Intent destiné à ReminderReceiver pour une tâche donnée.
     */
    public static Intent createReminderIntent(Context context, int taskId, String taskTitle, int userId) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra("TASK_ID", taskId);
        intent.putExtra("TASK_TITLE", taskTitle);
        intent.putExtra("USER_ID", userId);
        intent.setData(Uri.parse("taskflow://reminder/" + taskId));
        return intent;
    }

    /**
     * Annule un rappel programmé et efface la notification éventuelle d'une tâche supprimée.
     */
    public static void cancelReminder(Context context, int taskId) {
        if (taskId <= 0) {
            return;
        }
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setData(Uri.parse("taskflow://reminder/" + taskId));

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                taskId,
                intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (pendingIntent != null && alarmManager != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
        }

        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.cancel("task_" + taskId, taskId);
        }
    }
}
