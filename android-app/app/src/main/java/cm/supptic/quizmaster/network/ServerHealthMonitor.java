package cm.supptic.quizmaster.network;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import cm.supptic.quizmaster.BuildConfig;
import cm.supptic.quizmaster.util.ServerAvailability;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Surveillance centralisée de la disponibilité du backend (singleton).
 *
 * Une seule vérification à la fois (garde « en vol »), sondes espacées par
 * un délai progressif, annulation propre via {@link #stop()}. La sonde vise
 * {@code GET /health} : une réponse HTTP (même 401/403) prouve que le serveur
 * est joignable ; un délai dépassé évoque le réveil du plan gratuit Render ;
 * l'absence de réseau sur l'appareil est distinguée d'une panne serveur.
 * Aucun sondage permanent quand le serveur est actif.
 */
public final class ServerHealthMonitor {

    public interface Listener {
        void onState(ServerAvailability.State state, long elapsedSeconds);
    }

    private static volatile ServerHealthMonitor instance;

    public static ServerHealthMonitor getInstance() {
        if (instance == null) {
            synchronized (ServerHealthMonitor.class) {
                if (instance == null) instance = new ServerHealthMonitor();
            }
        }
        return instance;
    }

    private final ServerAvailability availability = new ServerAvailability();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(80, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .callTimeout(95, TimeUnit.SECONDS)
            .build();

    private Listener listener;
    private Context appContext;
    private boolean started;
    private boolean inFlight;
    private Call currentCall;
    private long attemptStartedAt;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            emit();
            if (started && needsTick()) handler.postDelayed(this, 1000);
        }
    };

    private final Runnable scheduledCheck = () -> {
        if (started) performCheck();
    };

    private ServerHealthMonitor() {
    }

    /** URL de santé déduite de l'unique constante BuildConfig.API_BASE_URL. */
    static String healthUrl() {
        String base = BuildConfig.API_BASE_URL;
        String sansPrefixe = base.endsWith("api/v1/") ? base.substring(0, base.length() - "api/v1/".length()) : base;
        return sansPrefixe + "health";
    }

    public synchronized void start(Context context, Listener newListener) {
        appContext = context.getApplicationContext();
        listener = newListener;
        if (started) {
            emit();
            return;
        }
        started = true;
        availability.reset();
        attemptStartedAt = SystemClock.elapsedRealtime();
        handler.removeCallbacks(tick);
        handler.post(tick);
        performCheck();
    }

    /** Arrêt propre : annule les rappels et l'appel en cours. */
    public synchronized void stop() {
        started = false;
        listener = null;
        handler.removeCallbacks(tick);
        handler.removeCallbacks(scheduledCheck);
        if (currentCall != null) currentCall.cancel();
        currentCall = null;
        inFlight = false;
    }

    /** Actualisation manuelle : une seule vérification à la fois. */
    public synchronized void checkNow() {
        if (!started || inFlight) return;
        handler.removeCallbacks(scheduledCheck);
        performCheck();
    }

    private boolean needsTick() {
        ServerAvailability.State state = availability.state();
        return state == ServerAvailability.State.VERIFICATION || state == ServerAvailability.State.REVEIL;
    }

    private void emit() {
        final Listener current = listener;
        if (current == null) return;
        final ServerAvailability.State state = availability.state();
        final long elapsed = Math.max(0, (SystemClock.elapsedRealtime() - attemptStartedAt) / 1000);
        // Les réponses OkHttp arrivent sur un thread réseau : l'interface
        // (TextView, etc.) doit toujours être mise à jour sur le thread principal.
        handler.post(() -> {
            if (listener == current && started) current.onState(state, elapsed);
        });
    }

    private synchronized void performCheck() {
        if (!started || inFlight || appContext == null) return;
        if (availability.state() == ServerAvailability.State.VERIFICATION
                || availability.state() == ServerAvailability.State.REVEIL) {
            // Le compteur repart à chaque nouvelle tentative rapprochée.
            attemptStartedAt = SystemClock.elapsedRealtime();
        }
        inFlight = true;
        Request request = new Request.Builder().url(healthUrl()).get().build();
        currentCall = http.newCall(request);
        currentCall.enqueue(new Callback() {
            @Override public void onResponse(Call call, Response response) {
                int code = response.code();
                response.close();
                onResponseReceived(code);
            }

            @Override public void onFailure(Call call, IOException t) {
                onRequestFailed(t);
            }
        });
    }

    private synchronized void onResponseReceived(int code) {
        inFlight = false;
        currentCall = null;
        if (!started) return;
        if (code == 502 || code == 503) {
            availability.onSlowOrUnavailable();
        } else {
            availability.onSuccess();
        }
        finishAttempt();
    }

    private synchronized void onRequestFailed(IOException t) {
        inFlight = false;
        currentCall = null;
        if (!started) return; // annulé par stop() : aucune transition
        if (!hasInternet()) {
            availability.onNoNetwork();
        } else {
            // Délai dépassé (réveil probable) ou autre échec réseau :
            // même transition, le compteur décidera du hors service.
            availability.onSlowOrUnavailable();
        }
        finishAttempt();
    }

    private void finishAttempt() {
        emit();
        handler.removeCallbacks(tick);
        if (needsTick()) handler.post(tick);
        long delay = ServerAvailability.delayBeforeNextCheck(
                availability.state(), availability.consecutiveFailures());
        if (delay > 0) {
            handler.removeCallbacks(scheduledCheck);
            handler.postDelayed(scheduledCheck, delay * 1000);
        }
    }

    private boolean hasInternet() {
        if (appContext == null) return true;
        try {
            ConnectivityManager manager =
                    (ConnectivityManager) appContext.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (manager == null || manager.getActiveNetwork() == null) return false;
            NetworkCapabilities capabilities = manager.getNetworkCapabilities(manager.getActiveNetwork());
            return capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (SecurityException e) {
            // Permission ACCESS_NETWORK_STATE absente ou refusée : ne jamais
            // planter le processus ; considérer le réseau comme présent.
            return true;
        }
    }
}
