package cm.supptic.quizmaster.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import cm.supptic.quizmaster.BuildConfig;
import cm.supptic.quizmaster.R;
import cm.supptic.quizmaster.model.Models;
import cm.supptic.quizmaster.network.ApiClient;
import cm.supptic.quizmaster.util.ApiCallback;
import cm.supptic.quizmaster.util.BottomNav;
import cm.supptic.quizmaster.util.TokenStore;

/** Profil : informations du compte fournies par le backend (aucune donnée inventée). */
public class ProfileActivity extends AppCompatActivity {

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_profile);
        ((TextView) findViewById(R.id.profile_version)).setText(
                "QuizMaster " + BuildConfig.VERSION_NAME);
        BottomNav.bind(this, "profile");
        findViewById(R.id.logout_btn).setOnClickListener(v -> {
            TokenStore.clear(this);
            startActivity(new Intent(this, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
        });
        ApiClient.get(this).me().enqueue(new ApiCallback<Models.User>(this) {
            @Override public void onSuccess(Models.User user) {
                ((TextView) findViewById(R.id.profile_name)).setText(user.full_name);
                ((TextView) findViewById(R.id.profile_email)).setText(user.email);
                if (user.full_name != null && !user.full_name.isEmpty()) {
                    ((TextView) findViewById(R.id.profile_avatar))
                            .setText(user.full_name.substring(0, 1).toUpperCase());
                }
            }
            @Override public void onFailure(retrofit2.Call<Models.User> call, Throwable t) {
                Toast.makeText(ProfileActivity.this,
                        "Profil indisponible : vérifiez le réseau, puis rouvrez cet écran.",
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}
