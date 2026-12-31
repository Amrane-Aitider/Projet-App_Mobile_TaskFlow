package com.example.taskflow;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Gestionnaire de session utilisateur basé sur SharedPreferences.
 * Stocke uniquement l'identifiant, le nom, l'email et l'état de connexion
 * (jamais le mot de passe).
 */
public class SessionManager {

    private static final String PREF_NAME = "TaskFlowSession";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_EMAIL = "user_email";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Enregistre les informations de session après une connexion réussie.
     */
    public void createSession(User user) {
        prefs.edit()
                .putBoolean(KEY_IS_LOGGED_IN, true)
                .putInt(KEY_USER_ID, user.getId())
                .putString(KEY_USER_NAME, user.getName())
                .putString(KEY_USER_EMAIL, user.getEmail())
                .apply();
    }

    /**
     * Indique si un utilisateur est actuellement connecté.
     */
    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false) && getUserId() != -1;
    }

    public int getUserId() {
        return prefs.getInt(KEY_USER_ID, -1);
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "");
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, "");
    }

    /**
     * Supprime toutes les données de session lors de la déconnexion.
     */
    public void clearSession() {
        prefs.edit().clear().apply();
    }
}
