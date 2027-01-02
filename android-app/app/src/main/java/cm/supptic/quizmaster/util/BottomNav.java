package cm.supptic.quizmaster.util;

import android.app.Activity;
import android.content.Intent;
import android.graphics.PorterDuff;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import cm.supptic.quizmaster.R;
import cm.supptic.quizmaster.ui.HomeActivity;
import cm.supptic.quizmaster.ui.ProfileActivity;
import cm.supptic.quizmaster.ui.StatisticsActivity;

/** Barre de navigation inférieure partagée : Accueil, Statistiques, Profil. */
public final class BottomNav {

    private BottomNav() {
    }

    /** Branche les trois onglets ; {@code current} = "home", "stats" ou "profile". */
    public static void bind(Activity activity, String current) {
        bind(activity, R.id.nav_home, R.id.nav_home_icon, R.id.nav_home_label, "home", current,
                HomeActivity.class);
        bind(activity, R.id.nav_stats, R.id.nav_stats_icon, R.id.nav_stats_label, "stats", current,
                StatisticsActivity.class);
        bind(activity, R.id.nav_profile, R.id.nav_profile_icon, R.id.nav_profile_label, "profile", current,
                ProfileActivity.class);
    }

    private static void bind(Activity activity, int containerId, int iconId, int labelId,
                             String key, String current, Class<?> target) {
        View container = activity.findViewById(containerId);
        if (container == null) return;
        boolean selected = key.equals(current);
        int color = ContextCompat.getColor(activity,
                selected ? R.color.qm_brand : R.color.qm_on_surface_variant);
        ((TextView) activity.findViewById(labelId)).setTextColor(color);
        ((ImageView) activity.findViewById(iconId)).setColorFilter(color, PorterDuff.Mode.SRC_IN);
        if (!selected) {
            container.setOnClickListener(v -> {
                Intent intent = new Intent(activity, target);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                activity.startActivity(intent);
            });
        }
    }
}
