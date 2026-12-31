package cm.supptic.quizmaster.util;

import android.content.Context;
import android.widget.Toast;
import org.json.JSONObject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Gestion commune des erreurs serveur et réseau. */
public abstract class ApiCallback<T> implements Callback<T> {
    private final Context context;
    protected ApiCallback(Context c) { context = c; }

    public abstract void onSuccess(T body);
    public void onDone() {}

    @Override public void onResponse(Call<T> call, Response<T> response) {
        onDone();
        if (response.isSuccessful() && response.body() != null) { onSuccess(response.body()); return; }
        String message = "Erreur serveur (" + response.code() + ")";
        try {
            message = new JSONObject(response.errorBody().string()).getString("detail");
        } catch (Exception ignored) { }
        show(message);
    }

    @Override public void onFailure(Call<T> call, Throwable t) {
        onDone();
        show("Connexion impossible. Vérifiez le réseau et le serveur.");
    }

    private void show(String m) { Toast.makeText(context, m, Toast.LENGTH_LONG).show(); }
}
