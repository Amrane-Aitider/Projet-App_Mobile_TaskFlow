package com.example.taskflow;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Gestionnaire de la base de données SQLite locale (taskflow.db).
 * Contient les tables users, projects et tasks avec intégrité référentielle.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "taskflow.db";
    private static final int DATABASE_VERSION = 1;

    // Noms des tables
    public static final String TABLE_USERS = "users";
    public static final String TABLE_PROJECTS = "projects";
    public static final String TABLE_TASKS = "tasks";

    // Colonnes de la table users
    public static final String COL_USER_ID = "id";
    public static final String COL_USER_NAME = "name";
    public static final String COL_USER_EMAIL = "email";
    public static final String COL_USER_PASSWORD_HASH = "password_hash";

    // Colonnes de la table projects
    public static final String COL_PROJECT_ID = "id";
    public static final String COL_PROJECT_USER_ID = "user_id";
    public static final String COL_PROJECT_NAME = "name";
    public static final String COL_PROJECT_DESCRIPTION = "description";

    // Colonnes de la table tasks
    public static final String COL_TASK_ID = "id";
    public static final String COL_TASK_PROJECT_ID = "project_id";
    public static final String COL_TASK_TITLE = "title";
    public static final String COL_TASK_DESCRIPTION = "description";
    public static final String COL_TASK_STATUS = "status";
    public static final String COL_TASK_PRIORITY = "priority";
    public static final String COL_TASK_DUE_DATE = "due_date";
    public static final String COL_TASK_NOTES = "notes";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /**
     * Active les clés étrangères SQLite à chaque ouverture de la base.
     */
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Table des utilisateurs
        String createUsersTable = "CREATE TABLE " + TABLE_USERS + " ("
                + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_NAME + " TEXT NOT NULL, "
                + COL_USER_EMAIL + " TEXT UNIQUE NOT NULL, "
                + COL_USER_PASSWORD_HASH + " TEXT NOT NULL"
                + ")";

        // Table des projets liée à users avec suppression en cascade
        String createProjectsTable = "CREATE TABLE " + TABLE_PROJECTS + " ("
                + COL_PROJECT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_PROJECT_USER_ID + " INTEGER NOT NULL, "
                + COL_PROJECT_NAME + " TEXT NOT NULL, "
                + COL_PROJECT_DESCRIPTION + " TEXT, "
                + "FOREIGN KEY(" + COL_PROJECT_USER_ID + ") REFERENCES "
                + TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE"
                + ")";

        // Table des tâches liée à projects avec suppression en cascade
        String createTasksTable = "CREATE TABLE " + TABLE_TASKS + " ("
                + COL_TASK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TASK_PROJECT_ID + " INTEGER NOT NULL, "
                + COL_TASK_TITLE + " TEXT NOT NULL, "
                + COL_TASK_DESCRIPTION + " TEXT, "
                + COL_TASK_STATUS + " TEXT DEFAULT 'TODO', "
                + COL_TASK_PRIORITY + " TEXT DEFAULT 'MEDIUM', "
                + COL_TASK_DUE_DATE + " TEXT, "
                + COL_TASK_NOTES + " TEXT, "
                + "FOREIGN KEY(" + COL_TASK_PROJECT_ID + ") REFERENCES "
                + TABLE_PROJECTS + "(" + COL_PROJECT_ID + ") ON DELETE CASCADE"
                + ")";

        db.execSQL(createUsersTable);
        db.execSQL(createProjectsTable);
        db.execSQL(createTasksTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // En cas de montée de version, recréation propre des tables dans l'ordre inverse des dépendances
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASKS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PROJECTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    /**
     * Vérifie si une adresse email (déjà normalisée) existe déjà dans la table users.
     */
    public boolean isEmailExists(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID},
                COL_USER_EMAIL + " = ?",
                new String[]{email},
                null,
                null,
                null
        )) {
            return cursor.moveToFirst();
        }
    }

    /**
     * Insère un nouvel utilisateur en base et retourne son identifiant, ou -1 en cas d'échec.
     */
    public long insertUser(User user) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_USER_NAME, user.getName());
        values.put(COL_USER_EMAIL, user.getEmail());
        values.put(COL_USER_PASSWORD_HASH, user.getPasswordHash());
        return db.insert(TABLE_USERS, null, values);
    }

    /**
     * Recherche un utilisateur par son adresse email normalisée.
     * Retourne null si aucun compte ne correspond.
     */
    public User getUserByEmail(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID, COL_USER_NAME, COL_USER_EMAIL, COL_USER_PASSWORD_HASH},
                COL_USER_EMAIL + " = ?",
                new String[]{email},
                null,
                null,
                null
        )) {
            if (cursor.moveToFirst()) {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_ID));
                String name = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_NAME));
                String userEmail = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_EMAIL));
                String passwordHash = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_PASSWORD_HASH));
                return new User(id, name, userEmail, passwordHash);
            }
            return null;
        }
    }

    // =========================================================================
    // CRUD DES PROJETS (avec vérification systématique de l'utilisateur)
    // =========================================================================

    /**
     * Ajoute un projet pour l'utilisateur donné et retourne son identifiant, ou -1 en cas d'échec.
     */
    public long insertProject(Project project) {
        if (project == null || project.getUserId() <= 0 || project.getName() == null || project.getName().trim().isEmpty()) {
            return -1;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_PROJECT_USER_ID, project.getUserId());
        values.put(COL_PROJECT_NAME, project.getName().trim());
        values.put(COL_PROJECT_DESCRIPTION, project.getDescription() != null ? project.getDescription().trim() : "");
        return db.insert(TABLE_PROJECTS, null, values);
    }

    /**
     * Récupère tous les projets appartenant à l'utilisateur connecté.
     */
    public List<Project> getProjectsByUser(int userId) {
        List<Project> projects = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_PROJECTS,
                new String[]{COL_PROJECT_ID, COL_PROJECT_USER_ID, COL_PROJECT_NAME, COL_PROJECT_DESCRIPTION},
                COL_PROJECT_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                COL_PROJECT_ID + " DESC"
        )) {
            while (cursor.moveToNext()) {
                projects.add(mapCursorToProject(cursor));
            }
        }
        return projects;
    }

    /**
     * Récupère un projet par son identifiant uniquement s'il appartient à l'utilisateur connecté.
     */
    public Project getProjectById(int projectId, int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_PROJECTS,
                new String[]{COL_PROJECT_ID, COL_PROJECT_USER_ID, COL_PROJECT_NAME, COL_PROJECT_DESCRIPTION},
                COL_PROJECT_ID + " = ? AND " + COL_PROJECT_USER_ID + " = ?",
                new String[]{String.valueOf(projectId), String.valueOf(userId)},
                null,
                null,
                null
        )) {
            if (cursor.moveToFirst()) {
                return mapCursorToProject(cursor);
            }
            return null;
        }
    }

    /**
     * Modifie un projet existant s'il appartient bien à l'utilisateur connecté.
     */
    public boolean updateProject(Project project, int userId) {
        if (project == null || project.getName() == null || project.getName().trim().isEmpty()) {
            return false;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_PROJECT_NAME, project.getName().trim());
        values.put(COL_PROJECT_DESCRIPTION, project.getDescription() != null ? project.getDescription().trim() : "");

        int rowsAffected = db.update(
                TABLE_PROJECTS,
                values,
                COL_PROJECT_ID + " = ? AND " + COL_PROJECT_USER_ID + " = ?",
                new String[]{String.valueOf(project.getId()), String.valueOf(userId)}
        );
        return rowsAffected > 0;
    }

    /**
     * Supprime un projet appartenant à l'utilisateur connecté.
     * Les tâches associées sont supprimées automatiquement grâce à ON DELETE CASCADE.
     */
    public boolean deleteProject(int projectId, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rowsDeleted = db.delete(
                TABLE_PROJECTS,
                COL_PROJECT_ID + " = ? AND " + COL_PROJECT_USER_ID + " = ?",
                new String[]{String.valueOf(projectId), String.valueOf(userId)}
        );
        return rowsDeleted > 0;
    }

    private Project mapCursorToProject(Cursor cursor) {
        int id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PROJECT_ID));
        int ownerId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PROJECT_USER_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(COL_PROJECT_NAME));
        String description = cursor.getString(cursor.getColumnIndexOrThrow(COL_PROJECT_DESCRIPTION));
        return new Project(id, ownerId, name, description != null ? description : "");
    }

    // =========================================================================
    // CRUD DES TÂCHES (avec vérification systématique de l'utilisateur)
    // =========================================================================

    /**
     * Ajoute une tâche dans un projet appartenant à l'utilisateur connecté.
     */
    public long insertTask(Task task, int userId) {
        if (task == null || task.getTitle() == null || task.getTitle().trim().isEmpty()) {
            return -1;
        }
        // Vérification que le projet cible appartient bien à l'utilisateur
        if (getProjectById(task.getProjectId(), userId) == null) {
            return -1;
        }

        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TASK_PROJECT_ID, task.getProjectId());
        values.put(COL_TASK_TITLE, task.getTitle().trim());
        values.put(COL_TASK_DESCRIPTION, task.getDescription() != null ? task.getDescription().trim() : "");
        values.put(COL_TASK_STATUS, task.getStatus() != null ? task.getStatus() : "TODO");
        values.put(COL_TASK_PRIORITY, task.getPriority() != null ? task.getPriority() : "MEDIUM");
        values.put(COL_TASK_DUE_DATE, task.getDueDate() != null ? task.getDueDate().trim() : "");
        values.put(COL_TASK_NOTES, task.getNotes() != null ? task.getNotes().trim() : "");
        return db.insert(TABLE_TASKS, null, values);
    }

    /**
     * Récupère toutes les tâches d'un projet appartenant à l'utilisateur connecté.
     */
    public List<Task> getTasksByProject(int projectId, int userId) {
        List<Task> tasks = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT t.* FROM " + TABLE_TASKS + " t "
                + "INNER JOIN " + TABLE_PROJECTS + " p ON t." + COL_TASK_PROJECT_ID + " = p." + COL_PROJECT_ID + " "
                + "WHERE t." + COL_TASK_PROJECT_ID + " = ? AND p." + COL_PROJECT_USER_ID + " = ? "
                + "ORDER BY t." + COL_TASK_ID + " DESC";

        try (Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(projectId), String.valueOf(userId)})) {
            while (cursor.moveToNext()) {
                tasks.add(mapCursorToTask(cursor));
            }
        }
        return tasks;
    }

    /**
     * Récupère toutes les tâches de l'utilisateur connecté, tous projets confondus.
     */
    public List<Task> getAllTasksByUser(int userId) {
        List<Task> tasks = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT t.* FROM " + TABLE_TASKS + " t "
                + "INNER JOIN " + TABLE_PROJECTS + " p ON t." + COL_TASK_PROJECT_ID + " = p." + COL_PROJECT_ID + " "
                + "WHERE p." + COL_PROJECT_USER_ID + " = ? "
                + "ORDER BY t." + COL_TASK_ID + " DESC";

        try (Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)})) {
            while (cursor.moveToNext()) {
                tasks.add(mapCursorToTask(cursor));
            }
        }
        return tasks;
    }

    /**
     * Récupère une tâche par son identifiant uniquement si son projet appartient à l'utilisateur connecté.
     */
    public Task getTaskById(int taskId, int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT t.* FROM " + TABLE_TASKS + " t "
                + "INNER JOIN " + TABLE_PROJECTS + " p ON t." + COL_TASK_PROJECT_ID + " = p." + COL_PROJECT_ID + " "
                + "WHERE t." + COL_TASK_ID + " = ? AND p." + COL_PROJECT_USER_ID + " = ?";

        try (Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(taskId), String.valueOf(userId)})) {
            if (cursor.moveToFirst()) {
                return mapCursorToTask(cursor);
            }
            return null;
        }
    }

    /**
     * Met à jour une tâche si elle appartient à un projet de l'utilisateur connecté.
     */
    public boolean updateTask(Task task, int userId) {
        if (task == null || task.getTitle() == null || task.getTitle().trim().isEmpty()) {
            return false;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TASK_TITLE, task.getTitle().trim());
        values.put(COL_TASK_DESCRIPTION, task.getDescription() != null ? task.getDescription().trim() : "");
        values.put(COL_TASK_STATUS, task.getStatus() != null ? task.getStatus() : "TODO");
        values.put(COL_TASK_PRIORITY, task.getPriority() != null ? task.getPriority() : "MEDIUM");
        values.put(COL_TASK_DUE_DATE, task.getDueDate() != null ? task.getDueDate().trim() : "");
        values.put(COL_TASK_NOTES, task.getNotes() != null ? task.getNotes().trim() : "");

        String whereClause = COL_TASK_ID + " = ? AND " + COL_TASK_PROJECT_ID + " IN ("
                + "SELECT " + COL_PROJECT_ID + " FROM " + TABLE_PROJECTS
                + " WHERE " + COL_PROJECT_USER_ID + " = ?)";
        int rowsAffected = db.update(
                TABLE_TASKS,
                values,
                whereClause,
                new String[]{String.valueOf(task.getId()), String.valueOf(userId)}
        );
        return rowsAffected > 0;
    }

    /**
     * Supprime une tâche si elle appartient à un projet de l'utilisateur connecté.
     */
    public boolean deleteTask(int taskId, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        String whereClause = COL_TASK_ID + " = ? AND " + COL_TASK_PROJECT_ID + " IN ("
                + "SELECT " + COL_PROJECT_ID + " FROM " + TABLE_PROJECTS
                + " WHERE " + COL_PROJECT_USER_ID + " = ?)";
        int rowsDeleted = db.delete(
                TABLE_TASKS,
                whereClause,
                new String[]{String.valueOf(taskId), String.valueOf(userId)}
        );
        return rowsDeleted > 0;
    }

    private Task mapCursorToTask(Cursor cursor) {
        int id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_TASK_ID));
        int projectId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_TASK_PROJECT_ID));
        String title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TASK_TITLE));
        String description = cursor.getString(cursor.getColumnIndexOrThrow(COL_TASK_DESCRIPTION));
        String status = cursor.getString(cursor.getColumnIndexOrThrow(COL_TASK_STATUS));
        String priority = cursor.getString(cursor.getColumnIndexOrThrow(COL_TASK_PRIORITY));
        String dueDate = cursor.getString(cursor.getColumnIndexOrThrow(COL_TASK_DUE_DATE));
        String notes = cursor.getString(cursor.getColumnIndexOrThrow(COL_TASK_NOTES));
        return new Task(
                id,
                projectId,
                title,
                description != null ? description : "",
                status != null ? status : "TODO",
                priority != null ? priority : "MEDIUM",
                dueDate != null ? dueDate : "",
                notes != null ? notes : ""
        );
    }
}
