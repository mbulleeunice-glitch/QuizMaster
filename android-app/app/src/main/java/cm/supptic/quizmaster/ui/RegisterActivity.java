package cm.supptic.quizmaster.ui;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import cm.supptic.quizmaster.R;
import cm.supptic.quizmaster.model.Models.*;
import cm.supptic.quizmaster.network.ApiClient;
import cm.supptic.quizmaster.util.ApiCallback;
import cm.supptic.quizmaster.util.PasswordToggle;

public class RegisterActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_register);
        EditText name = findViewById(R.id.name), email = findViewById(R.id.email),
                 password = findViewById(R.id.password);
        Button submit = findViewById(R.id.submit);
        View progress = findViewById(R.id.progress);
        PasswordToggle.bind(password, (ImageButton) findViewById(R.id.toggle_password));
        submit.setOnClickListener(v -> {
            String n = name.getText().toString().trim(), e = email.getText().toString().trim(),
                   p = password.getText().toString();
            if (n.length() < 2) { name.setError("Nom trop court"); return; }
            if (!Patterns.EMAIL_ADDRESS.matcher(e).matches()) { email.setError("E-mail invalide"); return; }
            if (p.length() < 8) { password.setError("8 caractères minimum"); return; }
            submit.setEnabled(false);
            progress.setVisibility(View.VISIBLE);
            ApiClient.get(this).register(new RegisterRequest(e, p, n)).enqueue(new ApiCallback<User>(this) {
                @Override public void onDone() {
                    submit.setEnabled(true);
                    progress.setVisibility(View.GONE);
                }
                @Override public void onSuccess(User u) {
                    Toast.makeText(RegisterActivity.this, "Compte créé, connectez-vous", Toast.LENGTH_SHORT).show();
                    finish();
                }
            });
        });
    }
}
