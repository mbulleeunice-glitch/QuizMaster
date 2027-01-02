package cm.supptic.quizmaster.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import androidx.appcompat.app.AppCompatActivity;
import cm.supptic.quizmaster.R;
import cm.supptic.quizmaster.model.Models.*;
import cm.supptic.quizmaster.network.ApiClient;
import cm.supptic.quizmaster.util.ApiCallback;
import cm.supptic.quizmaster.util.PasswordToggle;
import cm.supptic.quizmaster.util.TokenStore;

public class LoginActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (TokenStore.get(this) != null) { openHome(); return; }
        setContentView(R.layout.activity_login);
        EditText email = findViewById(R.id.email), password = findViewById(R.id.password);
        Button submit = findViewById(R.id.submit);
        View progress = findViewById(R.id.progress);
        PasswordToggle.bind(password, (ImageButton) findViewById(R.id.toggle_password));
        findViewById(R.id.goRegister).setOnClickListener(v ->
            startActivity(new Intent(this, RegisterActivity.class)));
        submit.setOnClickListener(v -> {
            String e = email.getText().toString().trim(), p = password.getText().toString();
            if (e.isEmpty()) { email.setError("Champ obligatoire"); return; }
            if (p.isEmpty()) { password.setError("Champ obligatoire"); return; }
            submit.setEnabled(false);
            progress.setVisibility(View.VISIBLE);
            ApiClient.get(this).login(new LoginRequest(e, p)).enqueue(new ApiCallback<Token>(this) {
                @Override public void onDone() {
                    submit.setEnabled(true);
                    progress.setVisibility(View.GONE);
                }
                @Override public void onSuccess(Token t) {
                    TokenStore.save(LoginActivity.this, t.access_token);
                    openHome();
                }
            });
        });
    }
    private void openHome() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}
