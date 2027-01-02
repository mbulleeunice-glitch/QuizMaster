package cm.supptic.quizmaster.util;

import android.text.InputType;
import android.widget.EditText;
import android.widget.ImageButton;
import cm.supptic.quizmaster.R;

/** Bouton œil : affiche/masque le mot de passe saisi. */
public final class PasswordToggle {

    private PasswordToggle() {
    }

    public static void bind(EditText password, ImageButton toggle) {
        if (password == null || toggle == null) return;
        toggle.setOnClickListener(v -> {
            boolean visible = (password.getInputType() & InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD) != 0;
            if (visible) {
                password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                toggle.setImageResource(R.drawable.ic_eye);
                toggle.setContentDescription("Afficher le mot de passe");
            } else {
                password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                toggle.setImageResource(R.drawable.ic_eye_off);
                toggle.setContentDescription("Masquer le mot de passe");
            }
            password.setSelection(password.getText().length());
        });
    }
}
