package cm.supptic.quizmaster.ui;

import android.app.ProgressDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import cm.supptic.quizmaster.R;
import cm.supptic.quizmaster.model.Models.*;
import cm.supptic.quizmaster.network.ApiClient;
import cm.supptic.quizmaster.network.ServerHealthMonitor;
import cm.supptic.quizmaster.util.ApiCallback;
import cm.supptic.quizmaster.util.BottomNav;
import cm.supptic.quizmaster.util.ServerAvailability;
import cm.supptic.quizmaster.util.Session;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

public class HomeActivity extends AppCompatActivity {
    private static final int MAX_SIZE = 5 * 1024 * 1024;
    private ArrayAdapter<Course> adapter;
    private final java.util.List<Course> courses = new ArrayList<>();
    private Button upload;
    private ProgressDialog importDialog;
    private boolean coursesLoaded;
    private boolean coursesLoading;

    private final ActivityResultLauncher<String[]> picker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) sendFile(uri);
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_home);
        TextView welcome = findViewById(R.id.welcome);
        upload = findViewById(R.id.upload);
        adapter = new ArrayAdapter<Course>(this, R.layout.item_course, new ArrayList<>()) {
            @Override public View getView(int position, View convertView, android.view.ViewGroup parent) {
                View row = convertView != null ? convertView
                        : getLayoutInflater().inflate(R.layout.item_course, parent, false);
                Course course = getItem(position);
                ((TextView) row.findViewById(R.id.course_title)).setText(course.title);
                String meta = course.file_type != null ? course.file_type.toUpperCase() : "";
                if (course.created_at != null && course.created_at.length() >= 10) {
                    meta += " · " + course.created_at.substring(0, 10);
                }
                ((TextView) row.findViewById(R.id.course_meta)).setText(meta);
                return row;
            }
        };
        ((ListView) findViewById(R.id.courses)).setAdapter(adapter);
        ((ListView) findViewById(R.id.courses)).setOnItemClickListener((parent, view, position, id) ->
                generateQuiz(courses.get(position)));
        findViewById(R.id.stats).setOnClickListener(v ->
                startActivity(new Intent(this, StatisticsActivity.class)));

        upload.setOnClickListener(v -> picker.launch(new String[]{"*/*"}));
        findViewById(R.id.logout).setOnClickListener(v -> {
            Session.end(this);
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
        ApiClient.get(this).me().enqueue(new ApiCallback<User>(this) {
            @Override public void onSuccess(User u) {
                welcome.setText("Bienvenue, " + u.full_name);
                if (u.full_name != null && !u.full_name.isEmpty()) {
                    ((TextView) findViewById(R.id.avatar_initial))
                            .setText(u.full_name.substring(0, 1).toUpperCase());
                }
            }
        });
        loadCourses();
        demarrerIndicateurServeur();
        BottomNav.bind(this, "home");
    }

    private TextView serverDot;
    private TextView serverText;

    /**
     * Indicateur intelligent de disponibilité du backend : une seule sonde
     * centralisée (/health), états vert/orange/rouge/gris, compteur pendant
     * le réveil, toucher pour réessayer. Voir ServerHealthMonitor.
     */
    private void demarrerIndicateurServeur() {
        serverDot = findViewById(R.id.server_dot);
        serverText = findViewById(R.id.server_text);
        View zoneStatut = findViewById(R.id.server_status);
        zoneStatut.setOnClickListener(v -> ServerHealthMonitor.getInstance().checkNow());
        ServerHealthMonitor.getInstance().start(this, this::afficherEtatServeur);
    }

    private void afficherEtatServeur(ServerAvailability.State etat, long secondes) {
        if (serverText == null) return;
        String texte;
        int couleur;
        switch (etat) {
            case ACTIF:
                texte = "Serveur opérationnel";
                couleur = getColor(R.color.qm_success);
                // Premier chargement échoué (réveil, réseau coupé) : on le refait.
                if (!coursesLoaded) loadCourses();
                break;
            case REVEIL:
                texte = "Réveil du serveur en cours..." + (secondes > 0 ? " (" + secondes + " s)" : "");
                couleur = getColor(R.color.qm_warning);
                break;
            case HORS_SERVICE:
                texte = "Serveur indisponible — touchez pour réessayer";
                couleur = getColor(R.color.qm_error);
                break;
            case PAS_DE_CONNEXION:
                texte = "Pas de connexion Internet sur cet appareil";
                couleur = getColor(R.color.qm_neutral_dot);
                break;
            case VERIFICATION:
            default:
                texte = "Vérification du serveur..." + (secondes > 0 ? " (" + secondes + " s)" : "");
                couleur = getColor(R.color.qm_neutral_dot);
                break;
        }
        serverText.setText(texte);
        serverDot.setTextColor(couleur);
    }

    @Override protected void onDestroy() {
        ServerHealthMonitor.getInstance().stop();
        super.onDestroy();
    }

    /**
     * Génération du quiz : la première requête peut être lente (réveil du
     * serveur gratuit). Le dialogue indique le temps écoulé et fait défiler
     * des étapes au présent — aucune n'est annoncée comme terminée tant que
     * le serveur n'a pas répondu.
     */
    private void generateQuiz(Course course) {
        ProgressDialog dialog = new ProgressDialog(this);
        String[] etapes = {
                "Analyse du document en cours…",
                "Extraction des connaissances en cours…",
                "Construction des questions en cours…",
                "Préparation du quiz en cours…"
        };
        dialog.setTitle("Génération du quiz…");
        dialog.setMessage(etapes[0] + " (0 s)\n"
                + "Le serveur peut mettre environ une minute à se réveiller "
                + "lors d'une première requête. Merci de patienter.");
        dialog.setCancelable(false);
        dialog.show();
        final android.os.Handler compteur = new android.os.Handler(android.os.Looper.getMainLooper());
        final long debut = SystemClock.elapsedRealtime();
        final Runnable tick = new Runnable() {
            @Override public void run() {
                if (!dialog.isShowing()) return;
                long secondes = (SystemClock.elapsedRealtime() - debut) / 1000;
                String etape = etapes[(int) ((secondes / 5) % etapes.length)];
                dialog.setMessage(etape + " (" + secondes + " s)\n"
                        + "Le serveur peut mettre environ une minute à se réveiller "
                        + "lors d'une première requête. Merci de patienter.");
                compteur.postDelayed(this, 1000);
            }
        };
        compteur.post(tick);
        ApiClient.get(this).generate(new GenerateRequest(course.id))
                .enqueue(new ApiCallback<Quiz>(this) {
            @Override public void onDone() {
                compteur.removeCallbacks(tick);
                close(dialog);
            }
            @Override public void onSuccess(Quiz quiz) {
                if (isFinishing() || isDestroyed()) return;
                ArrayList<String> ids = new ArrayList<>(), statements = new ArrayList<>(),
                        options = new ArrayList<>();
                for (Question question : quiz.questions) {
                    ids.add(question.id);
                    statements.add(question.statement);
                    for (Option option : question.options) {
                        options.add(option.label + "|" + option.content);
                    }
                }
                Intent intent = new Intent(HomeActivity.this, QuizActivity.class);
                intent.putExtra(QuizActivity.EXTRA_QUIZ_ID, quiz.id);
                intent.putExtra(QuizActivity.EXTRA_SOURCE, quiz.source);
                intent.putStringArrayListExtra(QuizActivity.EXTRA_QUESTION_IDS, ids);
                intent.putStringArrayListExtra(QuizActivity.EXTRA_STATEMENTS, statements);
                intent.putStringArrayListExtra(QuizActivity.EXTRA_OPTIONS, options);
                startActivity(intent);
            }
        });
    }

    /** Ferme un dialogue sans planter si l'écran a disparu entre-temps. */
    private void close(ProgressDialog dialog) {
        if (dialog != null && dialog.isShowing() && !isDestroyed()) dialog.dismiss();
    }

    private void loadCourses() {
        if (coursesLoading) return;
        coursesLoading = true;
        ApiClient.get(this).courses().enqueue(new ApiCallback<CourseList>(this) {
            @Override public void onDone() { coursesLoading = false; }
            @Override public void onSuccess(CourseList list) {
                coursesLoaded = true;
                adapter.clear();
                courses.clear();
                for (Course c : list.items) {
                    courses.add(c);
                    adapter.add(c);
                }
                ((TextView) findViewById(R.id.courses_count)).setText(String.valueOf(courses.size()));
                findViewById(R.id.empty_courses).setVisibility(
                        courses.isEmpty() ? View.VISIBLE : View.GONE);
            }
        });
    }

    private void sendFile(Uri uri) {
        upload.setEnabled(false);
        importDialog = new ProgressDialog(this);
        importDialog.setTitle("Import du cours…");
        importDialog.setMessage("Lecture et envoi du document…");
        importDialog.setCancelable(false);
        importDialog.show();
        new Thread(() -> {
            try {
                String name = fileName(uri);
                if (!name.toLowerCase().matches(".*\\.(pdf|docx|md)")) {
                    fail("Choisissez un fichier PDF, DOCX ou Markdown");
                    return;
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                try (InputStream in = getContentResolver().openInputStream(uri)) {
                    byte[] buffer = new byte[8192];
                    int n;
                    while ((n = in.read(buffer)) != -1) {
                        out.write(buffer, 0, n);
                        if (out.size() > MAX_SIZE) { fail("Fichier de plus de 5 Mo"); return; }
                    }
                }
                String title = name.substring(0, name.lastIndexOf('.'));
                if (title.length() > 200) title = title.substring(0, 200);
                MultipartBody.Part file = MultipartBody.Part.createFormData("file", name,
                        RequestBody.create(out.toByteArray(), MediaType.parse("application/octet-stream")));
                RequestBody titlePart = RequestBody.create(title, MediaType.parse("text/plain"));
                ApiClient.get(this).upload(file, titlePart).enqueue(new ApiCallback<Course>(this) {
                    @Override public void onDone() {
                        upload.setEnabled(true);
                        close(importDialog);
                    }
                    @Override public void onSuccess(Course c) {
                        Toast.makeText(HomeActivity.this, "Cours importé", Toast.LENGTH_SHORT).show();
                        loadCourses();
                    }
                });
            } catch (Exception e) {
                fail("Lecture du fichier impossible");
            }
        }).start();
    }

    private String fileName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                return c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME));
            }
        }
        return "";
    }

    private void fail(String message) {
        runOnUiThread(() -> {
            upload.setEnabled(true);
            close(importDialog);
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        });
    }
}