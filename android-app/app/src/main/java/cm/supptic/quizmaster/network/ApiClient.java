package cm.supptic.quizmaster.network;

import android.content.Context;
import android.content.Intent;
import java.util.concurrent.TimeUnit;
import cm.supptic.quizmaster.ui.LoginActivity;
import cm.supptic.quizmaster.util.TokenStore;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    private static final String BASE_URL = "http://127.0.0.1:8000/api/v1/";
    private static ApiService service;

    public static synchronized ApiService get(Context context) {
        if (service != null) return service;
        Context app = context.getApplicationContext();
        OkHttpClient http = new OkHttpClient.Builder()
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(chain -> {
                Request request = chain.request();
                String path = request.url().encodedPath();
                boolean open = path.endsWith("/auth/login") || path.endsWith("/auth/register");
                String token = TokenStore.get(app);
                if (!open && token != null) {
                    request = request.newBuilder().header("Authorization", "Bearer " + token).build();
                }
                Response response = chain.proceed(request);
                if (!open && response.code() == 401) {   // jeton expiré : retour à la connexion
                    TokenStore.clear(app);
                    app.startActivity(new Intent(app, LoginActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
                }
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
}
