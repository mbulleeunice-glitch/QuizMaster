package cm.supptic.quizmaster.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import cm.supptic.quizmaster.R;
import cm.supptic.quizmaster.model.Models.User;
import cm.supptic.quizmaster.network.ApiClient;
import cm.supptic.quizmaster.util.ApiCallback;
import cm.supptic.quizmaster.util.TokenStore;

public class HomeActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_home);
        TextView welcome = findViewById(R.id.welcome);
        findViewById(R.id.logout).setOnClickListener(v -> {
            TokenStore.clear(this);
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
        ApiClient.get(this).me().enqueue(new ApiCallback<User>(this) {
            @Override public void onSuccess(User u) { welcome.setText("Bienvenue, " + u.full_name); }
        });
    }
}
