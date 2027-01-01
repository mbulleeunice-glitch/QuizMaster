package com.example.quizmaster;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.quizmaster.util.EdgeToEdgeHelper;
import com.example.quizmaster.util.UiMockDataProvider;

import java.util.Locale;

/**
 * Écran d'importation d'un cours (ESS-04).
 * Gère la sélection de fichier (PDF, DOCX, MD), la vérification locale (max 5 Mo)
 * et l'affichage des erreurs HTTP 413, 415 et 422.
 */
public class ImportCourseActivity extends AppCompatActivity {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;

    private EditText etCourseTitle;
    private TextView tvSelectedFilename;
    private TextView tvErrorMessage;
    private ProgressBar pbLoading;
    private Button btnSelectFile;
    private Button btnUploadCourse;

    private Uri selectedFileUri;
    private String selectedFileName;
    private long selectedFileSize = -1L;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<String[]> filePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::onFileSelected);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.apply(this);
        setContentView(R.layout.activity_import_course);

        etCourseTitle = findViewById(R.id.et_course_title);
        tvSelectedFilename = findViewById(R.id.tv_selected_filename);
        tvErrorMessage = findViewById(R.id.tv_error_message);
        pbLoading = findViewById(R.id.pb_loading);
        btnSelectFile = findViewById(R.id.btn_select_file);
        btnUploadCourse = findViewById(R.id.btn_upload_course);

        btnSelectFile.setOnClickListener(v -> openFilePicker());
        btnUploadCourse.setOnClickListener(v -> attemptUpload());
    }

    private void openFilePicker() {
        hideError();
        filePickerLauncher.launch(new String[]{
                "application/pdf",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "text/markdown",
                "text/plain",
                "*/*"
        });
    }

    private void onFileSelected(Uri uri) {
        if (uri == null) {
            return;
        }
        selectedFileUri = uri;
        selectedFileName = queryFileName(uri);
        selectedFileSize = queryFileSize(uri);
        tvSelectedFilename.setText(selectedFileName);
        hideError();
    }

    private void attemptUpload() {
        hideError();

        String title = etCourseTitle.getText() != null ? etCourseTitle.getText().toString().trim() : "";
        if (title.isEmpty()) {
            showError(getString(R.string.error_required));
            etCourseTitle.requestFocus();
            return;
        }

        if (selectedFileUri == null || selectedFileName == null) {
            showError(getString(R.string.import_no_file_selected));
            return;
        }

        String extension = extractSupportedExtension(selectedFileName);
        if (extension == null) {
            handleUploadHttpError(415);
            return;
        }

        if (selectedFileSize > MAX_FILE_SIZE_BYTES) {
            handleUploadHttpError(413);
            return;
        }

        setLoading(true);

        // TODO(API): Envoyer title + selectedFileUri en multipart/form-data vers POST /courses.
        // En cas d'erreur HTTP 413/415/422, appeler handleUploadHttpError(statusCode).
        handler.postDelayed(() -> {
            setLoading(false);
            UiMockDataProvider.addCourse(title, extension);
            Toast.makeText(this, R.string.import_title, Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, CourseListActivity.class));
            finish();
        }, 700L);
    }

    /**
     * Traduit les codes d'erreur HTTP d'importation en messages utilisateur explicites.
     */
    public void handleUploadHttpError(int httpCode) {
        if (httpCode == 413) {
            showError(getString(R.string.error_file_too_large));
        } else if (httpCode == 415) {
            showError(getString(R.string.error_unsupported_format));
        } else if (httpCode == 422) {
            showError(getString(R.string.error_unreadable_file));
        } else {
            showError(getString(R.string.error_generic));
        }
    }

    private String extractSupportedExtension(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".pdf")) {
            return "PDF";
        }
        if (lower.endsWith(".docx")) {
            return "DOCX";
        }
        if (lower.endsWith(".md")) {
            return "MD";
        }
        return null;
    }

    private String queryFileName(Uri uri) {
        String result = uri.getLastPathSegment();
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex >= 0) {
                    String displayName = cursor.getString(nameIndex);
                    if (displayName != null && !displayName.trim().isEmpty()) {
                        result = displayName;
                    }
                }
            }
        }
        return result != null ? result : "document";
    }

    private long queryFileSize(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    return cursor.getLong(sizeIndex);
                }
            }
        }
        return -1L;
    }

    private void setLoading(boolean loading) {
        pbLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnUploadCourse.setEnabled(!loading);
        btnSelectFile.setEnabled(!loading);
        etCourseTitle.setEnabled(!loading);
    }

    private void showError(String message) {
        tvErrorMessage.setText(message);
        tvErrorMessage.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        tvErrorMessage.setText("");
        tvErrorMessage.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
