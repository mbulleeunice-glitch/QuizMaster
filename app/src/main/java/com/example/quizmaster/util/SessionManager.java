package com.example.quizmaster.util;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Gestionnaire local de session utilisateur (token JWT, nom complet, e-mail).
 * Permet de vérifier la session au démarrage et de déconnecter l'utilisateur.
 */
public class SessionManager {

    private static final String PREF_NAME = "quizmaster_session";
    private static final String KEY_JWT_TOKEN = "jwt_token";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_EMAIL = "email";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(String token, String fullName, String email) {
        prefs.edit()
                .putString(KEY_JWT_TOKEN, token)
                .putString(KEY_FULL_NAME, fullName)
                .putString(KEY_EMAIL, email)
                .apply();
    }

    public boolean hasValidSession() {
        String token = getToken();
        return token != null && !token.trim().isEmpty();
    }

    public String getToken() {
        return prefs.getString(KEY_JWT_TOKEN, null);
    }

    public String getFullName() {
        return prefs.getString(KEY_FULL_NAME, "Étudiant");
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public void clearSession() {
        prefs.edit().clear().apply();
    }
}
