package cm.supptic.quizmaster.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.text.InputType;
import org.junit.Test;

public class PasswordToggleTest {
    @Test public void motDePasseMasqueNEstPasVisible() {
        assertFalse(PasswordToggle.isVisible(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD));
    }

    @Test public void motDePasseAfficheEstVisible() {
        assertTrue(PasswordToggle.isVisible(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD));
    }
}
