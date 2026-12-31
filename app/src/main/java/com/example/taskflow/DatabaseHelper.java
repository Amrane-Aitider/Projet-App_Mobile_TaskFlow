package com.example.taskflow;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Gestionnaire de la base de données SQLite locale (taskflow.db, version 2).
 * Tables : users, projects, tasks, members, comments.
 * Intégrité référentielle activée avec suppressions en cascade.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "taskflow.db";
    private static final int DATABASE_VERSION = 2;

    // Noms des tables
    public static final String TABLE_USERS = "users";
    public static final String TABLE_PROJECTS = "projects";
    public static final String TABLE_TASKS = "tasks";
    public static final String TABLE_MEMBERS = "members";
    public static final String TABLE_COMMENTS = "comments";

    // Colonnes users
    public static final String COL_USER_ID = "id";
    public static final String COL_USER_NAME = "name";
    public static final String COL_USER_EMAIL = "email";
    public static final String COL_USER_PASSWORD_HASH = "password_hash";

    // Colonnes projects
    public static final String COL_PROJECT_ID = "id";
    public static final String COL_PROJECT_USER_ID = "user_id";
    public static final String COL_PROJECT_NAME = "name";
    public static final String COL_PROJECT_DESCRIPTION = "description";

    // Colonnes tasks
    public static final String COL_TASK_ID = "id";
    public static final String COL_TASK_PROJECT_ID = "project_id";
    public static final String COL_TASK_TITLE = "title";
    public static final String COL_TASK_DESCRIPTION = "description";
    public static final String COL_TASK_STATUS = "status";
    public static final String COL_TASK_PRIORITY = "priority";
    public static final String COL_TASK_DUE_DATE = "due_date";
    public static final String COL_TASK_NOTES = "notes";

    // Colonnes members
    public static final String COL_MEMBER_ID = "id";
    public static final String COL_MEMBER_PROJECT_ID = "project_id";
    public static final String COL_MEMBER_NAME = "name";

    // Colonnes comments
    public static final String COL_COMMENT_ID = "id";
    public static final String COL_COMMENT_TASK_ID = "task_id";
    public static final String COL_COMMENT_CONTENT = "content";
    public static final String COL_COMMENT_CREATED_AT = "created_at";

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
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_USERS + " ("
                + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_NAME + " TEXT NOT NULL, "
                + COL_USER_EMAIL + " TEXT UNIQUE NOT NULL, "
                + COL_USER_PASSWORD_HASH + " TEXT NOT NULL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_PROJECTS + " ("
                + COL_PROJECT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_PROJECT_USER_ID + " INTEGER NOT NULL, "
                + COL_PROJECT_NAME + " TEXT NOT NULL, "
                + COL_PROJECT_DESCRIPTION + " TEXT, "
                + "FOREIGN KEY(" + COL_PROJECT_USER_ID + ") REFERENCES "
                + TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_TASKS + " ("
                + COL_TASK_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_TASK_PROJECT_ID + " INTEGER NOT NULL, "
                + COL_TASK_TITLE + " TEXT NOT NULL, "
                + COL_TASK_DESCRIPTION + " TEXT, "
                + COL_TASK_STATUS + " TEXT DEFAULT 'TODO', "
                + COL_TASK_PRIORITY + " TEXT DEFAULT 'MEDIUM', "
                + COL_TASK_DUE_DATE + " TEXT, "
                + COL_TASK_NOTES + " TEXT, "
                + "FOREIGN KEY(" + COL_TASK_PROJECT_ID + ") REFERENCES "
                + TABLE_PROJECTS + "(" + COL_PROJECT_ID + ") ON DELETE CASCADE)");

        createMembersAndCommentsTables(db);
    }

    /**
     * Migration non destructive de la version 1 vers la version 2 :
     * ajoute les tables members et comments sans supprimer les comptes, projets ni tâches existants.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            createMembersAndCommentsTables(db);
        }
    }

    private void createMembersAndCommentsTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_MEMBERS + " ("
                + COL_MEMBER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_MEMBER_PROJECT_ID + " INTEGER NOT NULL, "
                + COL_MEMBER_NAME + " TEXT NOT NULL, "
                + "FOREIGN KEY(" + COL_MEMBER_PROJECT_ID + ") REFERENCES "
                + TABLE_PROJECTS + "(" + COL_PROJECT_ID + ") ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_COMMENTS + " ("
                + COL_COMMENT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_COMMENT_TASK_ID + " INTEGER NOT NULL, "
                + COL_COMMENT_CONTENT + " TEXT NOT NULL, "
                + COL_COMMENT_CREATED_AT + " TEXT NOT NULL, "
                + "FOREIGN KEY(" + COL_COMMENT_TASK_ID + ") REFERENCES "
                + TABLE_TASKS + "(" + COL_TASK_ID + ") ON DELETE CASCADE)");
    }

    // =========================================================================
    // UTILISATEURS
    // =========================================================================

    public boolean isEmailExists(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID},
                COL_USER_EMAIL + " = ?",
                new String[]{email},
                null, null, null
        )) {
            return cursor.moveToFirst();
        }
    }

    public long insertUser(User user) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_USER_NAME, user.getName());
        values.put(COL_USER_EMAIL, user.getEmail());
        values.put(COL_USER_PASSWORD_HASH, user.getPasswordHash());
        return db.insert(TABLE_USERS, null, values);
    }

    public User getUserByEmail(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{COL_USER_ID, COL_USER_NAME, COL_USER_EMAIL, COL_USER_PASSWORD_HASH},
                COL_USER_EMAIL + " = ?",
                new String[]{email},
                null, null, null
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
    // PROJETS (avec vérification systématique de l'utilisateur)
    // =========================================================================

    public long insertProject(Project project) {
        if (project == null || project.getUserId() <= 0
                || project.getName() == null || project.getName().trim().isEmpty()) {
            return -1;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_PROJECT_USER_ID, project.getUserId());
        values.put(COL_PROJECT_NAME, project.getName().trim());
        values.put(COL_PROJECT_DESCRIPTION, project.getDescription() != null ? project.getDescription().trim() : "");
        return db.insert(TABLE_PROJECTS, null, values);
    }

    public List<Project> getProjectsByUser(int userId) {
        List<Project> projects = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_PROJECTS,
                new String[]{COL_PROJECT_ID, COL_PROJECT_USER_ID, COL_PROJECT_NAME, COL_PROJECT_DESCRIPTION},
                COL_PROJECT_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null, null,
                COL_PROJECT_ID + " DESC"
        )) {
            while (cursor.moveToNext()) {
                projects.add(mapCursorToProject(cursor));
            }
        }
        return projects;
    }

    public Project getProjectById(int projectId, int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_PROJECTS,
                new String[]{COL_PROJECT_ID, COL_PROJECT_USER_ID, COL_PROJECT_NAME, COL_PROJECT_DESCRIPTION},
                COL_PROJECT_ID + " = ? AND " + COL_PROJECT_USER_ID + " = ?",
                new String[]{String.valueOf(projectId), String.valueOf(userId)},
                null, null, null
        )) {
            if (cursor.moveToFirst()) {
                return mapCursorToProject(cursor);
            }
            return null;
        }
    }

    public boolean isProjectNameExists(int userId, String name, int excludeProjectId) {
        if (name == null) {
            return false;
        }
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_PROJECTS,
                new String[]{COL_PROJECT_ID},
                COL_PROJECT_USER_ID + " = ? AND LOWER(" + COL_PROJECT_NAME + ") = LOWER(?) AND " + COL_PROJECT_ID + " != ?",
                new String[]{String.valueOf(userId), name.trim(), String.valueOf(excludeProjectId)},
                null, null, null
        )) {
            return cursor.moveToFirst();
        }
    }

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
    // MEMBRES DES PROJETS (avec vérification de propriété du projet)
    // =========================================================================

    public long insertMember(int projectId, String name, int userId) {
        if (name == null || name.trim().isEmpty() || getProjectById(projectId, userId) == null) {
            return -1;
        }
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_MEMBER_PROJECT_ID, projectId);
        values.put(COL_MEMBER_NAME, name.trim());
        return db.insert(TABLE_MEMBERS, null, values);
    }

    public List<Member> getMembersByProject(int projectId, int userId) {
        List<Member> members = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT m.* FROM " + TABLE_MEMBERS + " m "
                + "INNER JOIN " + TABLE_PROJECTS + " p ON m." + COL_MEMBER_PROJECT_ID + " = p." + COL_PROJECT_ID + " "
                + "WHERE m." + COL_MEMBER_PROJECT_ID + " = ? AND p." + COL_PROJECT_USER_ID + " = ? "
                + "ORDER BY m." + COL_MEMBER_ID + " ASC";

        try (Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(projectId), String.valueOf(userId)})) {
            while (cursor.moveToNext()) {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_MEMBER_ID));
                int pid = cursor.getInt(cursor.getColumnIndexOrThrow(COL_MEMBER_PROJECT_ID));
                String memberName = cursor.getString(cursor.getColumnIndexOrThrow(COL_MEMBER_NAME));
                members.add(new Member(id, pid, memberName));
            }
        }
        return members;
    }

    public int getMemberCountByProject(int projectId, int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT COUNT(*) FROM " + TABLE_MEMBERS + " m "
                + "INNER JOIN " + TABLE_PROJECTS + " p ON m." + COL_MEMBER_PROJECT_ID + " = p." + COL_PROJECT_ID + " "
                + "WHERE m." + COL_MEMBER_PROJECT_ID + " = ? AND p." + COL_PROJECT_USER_ID + " = ?";
        try (Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(projectId), String.valueOf(userId)})) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
            return 0;
        }
    }

    public boolean isMemberExists(int projectId, String name, int userId) {
        if (name == null) {
            return false;
        }
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT m." + COL_MEMBER_ID + " FROM " + TABLE_MEMBERS + " m "
                + "INNER JOIN " + TABLE_PROJECTS + " p ON m." + COL_MEMBER_PROJECT_ID + " = p." + COL_PROJECT_ID + " "
                + "WHERE m." + COL_MEMBER_PROJECT_ID + " = ? AND p." + COL_PROJECT_USER_ID + " = ? "
                + "AND LOWER(m." + COL_MEMBER_NAME + ") = LOWER(?)";
        try (Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(projectId), String.valueOf(userId), name.trim()})) {
            return cursor.moveToFirst();
        }
    }

    public boolean deleteMember(int memberId, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        String whereClause = COL_MEMBER_ID + " = ? AND " + COL_MEMBER_PROJECT_ID + " IN ("
                + "SELECT " + COL_PROJECT_ID + " FROM " + TABLE_PROJECTS
                + " WHERE " + COL_PROJECT_USER_ID + " = ?)";
        int rowsDeleted = db.delete(
                TABLE_MEMBERS,
                whereClause,
                new String[]{String.valueOf(memberId), String.valueOf(userId)}
        );
        return rowsDeleted > 0;
    }

    // =========================================================================
    // TÂCHES (avec vérification systématique de l'utilisateur)
    // =========================================================================

    public long insertTask(Task task, int userId) {
        if (task == null || task.getTitle() == null || task.getTitle().trim().isEmpty()) {
            return -1;
        }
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

    public boolean taskTitleExistsInProject(int projectId, String title, int userId) {
        if (title == null) {
            return false;
        }
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT t." + COL_TASK_ID + " FROM " + TABLE_TASKS + " t "
                + "INNER JOIN " + TABLE_PROJECTS + " p ON t." + COL_TASK_PROJECT_ID + " = p." + COL_PROJECT_ID + " "
                + "WHERE t." + COL_TASK_PROJECT_ID + " = ? AND p." + COL_PROJECT_USER_ID + " = ? "
                + "AND LOWER(t." + COL_TASK_TITLE + ") = LOWER(?)";
        try (Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(projectId), String.valueOf(userId), title.trim()})) {
            return cursor.moveToFirst();
        }
    }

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

    // =========================================================================
    // COMMENTAIRES DES TÂCHES (avec vérification de propriété de la tâche)
    // =========================================================================

    public long insertComment(int taskId, String content, int userId) {
        if (content == null || content.trim().isEmpty() || getTaskById(taskId, userId) == null) {
            return -1;
        }
        String createdAt = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                .format(new Date());

        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_COMMENT_TASK_ID, taskId);
        values.put(COL_COMMENT_CONTENT, content.trim());
        values.put(COL_COMMENT_CREATED_AT, createdAt);
        return db.insert(TABLE_COMMENTS, null, values);
    }

    public List<Comment> getCommentsByTask(int taskId, int userId) {
        List<Comment> comments = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT c.* FROM " + TABLE_COMMENTS + " c "
                + "INNER JOIN " + TABLE_TASKS + " t ON c." + COL_COMMENT_TASK_ID + " = t." + COL_TASK_ID + " "
                + "INNER JOIN " + TABLE_PROJECTS + " p ON t." + COL_TASK_PROJECT_ID + " = p." + COL_PROJECT_ID + " "
                + "WHERE c." + COL_COMMENT_TASK_ID + " = ? AND p." + COL_PROJECT_USER_ID + " = ? "
                + "ORDER BY c." + COL_COMMENT_ID + " ASC";

        try (Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(taskId), String.valueOf(userId)})) {
            while (cursor.moveToNext()) {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_COMMENT_ID));
                int tid = cursor.getInt(cursor.getColumnIndexOrThrow(COL_COMMENT_TASK_ID));
                String content = cursor.getString(cursor.getColumnIndexOrThrow(COL_COMMENT_CONTENT));
                String createdAt = cursor.getString(cursor.getColumnIndexOrThrow(COL_COMMENT_CREATED_AT));
                comments.add(new Comment(id, tid, content, createdAt));
            }
        }
        return comments;
    }

    public boolean deleteComment(int commentId, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        String whereClause = COL_COMMENT_ID + " = ? AND " + COL_COMMENT_TASK_ID + " IN ("
                + "SELECT t." + COL_TASK_ID + " FROM " + TABLE_TASKS + " t "
                + "INNER JOIN " + TABLE_PROJECTS + " p ON t." + COL_TASK_PROJECT_ID + " = p." + COL_PROJECT_ID + " "
                + "WHERE p." + COL_PROJECT_USER_ID + " = ?)";
        int rowsDeleted = db.delete(
                TABLE_COMMENTS,
                whereClause,
                new String[]{String.valueOf(commentId), String.valueOf(userId)}
        );
        return rowsDeleted > 0;
    }
}
