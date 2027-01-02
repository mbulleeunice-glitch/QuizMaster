package cm.supptic.quizmaster.util;

import android.content.Context;

/** Fin de session : efface le jeton et les données locales de l'utilisateur. */
public final class Session {
    private Session() {
    }

    /** Sans cela, le compte suivant verrait hors connexion les résultats du précédent. */
    public static void end(Context context) {
        TokenStore.clear(context);
        new LocalCache(context).clear();
    }
}
