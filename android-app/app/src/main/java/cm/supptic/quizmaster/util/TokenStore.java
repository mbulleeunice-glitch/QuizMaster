package cm.supptic.quizmaster.util;

import android.content.Context;
import android.content.SharedPreferences;

/** Stockage du jeton d'accès (JWT) sur l'appareil. */
public class TokenStore {
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("session", Context.MODE_PRIVATE);
    }

    public static String get(Context c) { return get(prefs(c)); }
    public static void save(Context c, String t) { save(prefs(c), t); }
    public static void clear(Context c) { clear(prefs(c)); }

    // Variantes sur SharedPreferences : testables unitairement sans émulateur.
    static String get(SharedPreferences preferences) {
        return preferences.getString("token", null);
    }

    static void save(SharedPreferences preferences, String token) {
        preferences.edit().putString("token", token).apply();
    }

    static void clear(SharedPreferences preferences) {
        preferences.edit().clear().apply();
    }
}
