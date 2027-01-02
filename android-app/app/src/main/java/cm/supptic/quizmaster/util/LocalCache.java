package cm.supptic.quizmaster.util;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Cache SQLite local : dernier relevé de statistiques et historique des
 * tentatives, consultables hors connexion. Les données mises en cache sont
 * toujours signalées comme telles dans l'interface.
 */
public class LocalCache extends SQLiteOpenHelper {
    private static final String DB = "quizmaster_cache.db";
    private static final int VERSION = 1;

    public LocalCache(Context context) {
        super(context, DB, null, VERSION);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE statistics_cache ("
                + "id INTEGER PRIMARY KEY CHECK (id = 1), "
                + "total_attempts INTEGER, average_percentage REAL, "
                + "best_percentage REAL, cached_at TEXT)");
        db.execSQL("CREATE TABLE history_cache ("
                + "quiz_id TEXT PRIMARY KEY, title TEXT, "
                + "percentage REAL, submitted_at TEXT)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS history_cache");
        db.execSQL("DROP TABLE IF EXISTS statistics_cache");
        onCreate(db);
    }

    public void saveStatistics(int totalAttempts, double average, double best,
                               java.util.List<cm.supptic.quizmaster.model.Models.Attempt> history) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("id", 1);
        values.put("total_attempts", totalAttempts);
        values.put("average_percentage", average);
        values.put("best_percentage", best);
        values.put("cached_at", currentTimestamp());
        db.replace("statistics_cache", null, values);
        db.delete("history_cache", null, null);
        if (history != null) {
            for (cm.supptic.quizmaster.model.Models.Attempt attempt : history) {
                ContentValues row = new ContentValues();
                row.put("quiz_id", attempt.quiz_id);
                row.put("title", attempt.title);
                row.put("percentage", attempt.percentage);
                row.put("submitted_at", attempt.submitted_at);
                db.replace("history_cache", null, row);
            }
        }
        db.close();
    }

    /** Efface tout : appelé à la déconnexion. */
    public void clear() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("history_cache", null, null);
        db.delete("statistics_cache", null, null);
        db.close();
    }

    /** Horodatage ISO 8601 compatible API 24 (java.time exige API 26). */
    private static String currentTimestamp() {
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US);
        format.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return format.format(new java.util.Date());
    }

    /** Renvoie le résumé mis en cache, ou null s'il n'existe pas encore. */
    public double[] loadStatisticsSummary() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query("statistics_cache",
                new String[]{"total_attempts", "average_percentage", "best_percentage"},
                null, null, null, null, null);
        double[] result = null;
        if (cursor.moveToFirst()) {
            result = new double[]{cursor.getInt(0), cursor.getDouble(1), cursor.getDouble(2)};
        }
        cursor.close();
        db.close();
        return result;
    }

    public java.util.List<cm.supptic.quizmaster.model.Models.Attempt> loadHistory() {
        java.util.List<cm.supptic.quizmaster.model.Models.Attempt> history = new java.util.ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query("history_cache",
                new String[]{"quiz_id", "title", "percentage", "submitted_at"},
                null, null, null, null, "submitted_at DESC");
        while (cursor.moveToNext()) {
            cm.supptic.quizmaster.model.Models.Attempt attempt =
                    new cm.supptic.quizmaster.model.Models.Attempt();
            attempt.quiz_id = cursor.getString(0);
            attempt.title = cursor.getString(1);
            attempt.percentage = cursor.getDouble(2);
            attempt.submitted_at = cursor.getString(3);
            history.add(attempt);
        }
        cursor.close();
        db.close();
        return history;
    }
}
