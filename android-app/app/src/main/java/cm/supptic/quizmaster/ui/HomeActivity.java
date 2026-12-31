package cm.supptic.quizmaster.ui;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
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
import cm.supptic.quizmaster.util.ApiCallback;
import cm.supptic.quizmaster.util.TokenStore;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

public class HomeActivity extends AppCompatActivity {
    private static final int MAX_SIZE = 5 * 1024 * 1024;
    private ArrayAdapter<String> adapter;
    private Button upload;

    private final ActivityResultLauncher<String[]> picker = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) sendFile(uri);
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_home);
        TextView welcome = findViewById(R.id.welcome);
        upload = findViewById(R.id.upload);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>());
        ((ListView) findViewById(R.id.courses)).setAdapter(adapter);

        upload.setOnClickListener(v -> picker.launch(new String[]{"*/*"}));
        findViewById(R.id.logout).setOnClickListener(v -> {
            TokenStore.clear(this);
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
        ApiClient.get(this).me().enqueue(new ApiCallback<User>(this) {
            @Override public void onSuccess(User u) { welcome.setText("Bienvenue, " + u.full_name); }
        });
        loadCourses();
    }

    private void loadCourses() {
        ApiClient.get(this).courses().enqueue(new ApiCallback<CourseList>(this) {
            @Override public void onSuccess(CourseList list) {
                adapter.clear();
                for (Course c : list.items) adapter.add(c.title + " (" + c.file_type + ")");
            }
        });
    }

    private void sendFile(Uri uri) {
        upload.setEnabled(false);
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
                    @Override public void onDone() { upload.setEnabled(true); }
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
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        });
    }
}