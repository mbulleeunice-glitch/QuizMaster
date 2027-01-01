package cm.supptic.quizmaster.util;

import android.content.Context;
import android.content.SharedPreferences;

public class TokenStore {
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("session", Context.MODE_PRIVATE);
    }
    public static String get(Context c) { return prefs(c).getString("token", null); }
    public static void save(Context c, String t) { prefs(c).edit().putString("token", t).apply(); }
    public static void clear(Context c) { prefs(c).edit().clear().apply(); }
}
