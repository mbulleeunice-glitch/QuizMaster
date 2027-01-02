package cm.supptic.quizmaster.network;

import android.content.Context;
import android.content.Intent;
import java.util.concurrent.TimeUnit;
import cm.supptic.quizmaster.BuildConfig;
import cm.supptic.quizmaster.ui.LoginActivity;
import cm.supptic.quizmaster.util.Session;
import cm.supptic.quizmaster.util.TokenStore;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    // URL selon le type de build (BuildConfig) : émulateur en debug,
    // HTTPS Render en release. Délais >= 120 s pour couvrir le réveil
    // du service gratuit Render (voir documentation/deploiement.md).
    private static final String BASE_URL = BuildConfig.API_BASE_URL;
    private static ApiService service;

    public static synchronized ApiService get(Context context) {
        if (service != null) return service;
        Context app = context.getApplicationContext();
        OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .callTimeout(180, TimeUnit.SECONDS)
            .addInterceptor(chain -> {
                Request request = chain.request();
                String path = request.url().encodedPath();
                boolean open = path.endsWith("/auth/login") || path.endsWith("/auth/register");
                String token = TokenStore.get(app);
                if (!open && token != null) {
                    request = request.newBuilder().header("Authorization", "Bearer " + token).build();
                }
                Response response = chain.proceed(request);
                if (!open && response.code() == 401) expireSession(app, token);
                return response;
            })
            .build();
        service = new Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService.class);
        return service;
    }

    /**
     * Jeton expiré : retour à la connexion, une seule fois même si plusieurs
     * requêtes échouent ensemble, et sans toucher à une session plus récente.
     */
    private static synchronized void expireSession(Context app, String token) {
        if (token == null || !token.equals(TokenStore.get(app))) return;
        Session.end(app);
        app.startActivity(new Intent(app, LoginActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }
}
