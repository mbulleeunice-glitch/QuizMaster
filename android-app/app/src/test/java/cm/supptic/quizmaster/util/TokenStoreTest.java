package cm.supptic.quizmaster.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

/** Gestion du jeton : sauvegarde, lecture, effacement (SharedPreferences factice). */
public class TokenStoreTest {

    private final Map<String, Object> values = new HashMap<>();

    private SharedPreferences fakePreferences() {
        return (SharedPreferences) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[]{SharedPreferences.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getString":
                            return values.get(args[0]);
                        case "edit":
                            return Proxy.newProxyInstance(getClass().getClassLoader(),
                                    new Class<?>[]{SharedPreferences.Editor.class},
                                    (editorProxy, editorMethod, editorArgs) -> {
                                        switch (editorMethod.getName()) {
                                            case "putString":
                                                values.put((String) editorArgs[0], editorArgs[1]);
                                                return editorProxy;
                                            case "clear":
                                                values.clear();
                                                return editorProxy;
                                            case "apply":
                                            case "commit":
                                                return null;
                                            default:
                                                return editorProxy;
                                        }
                                    });
                        default:
                            return null;
                    }
                });
    }

    @Test public void saveThenReadThenClear() {
        SharedPreferences preferences = fakePreferences();
        assertNull(TokenStore.get(preferences));
        TokenStore.save(preferences, "jwt-de-test");
        assertEquals("jwt-de-test", TokenStore.get(preferences));
        TokenStore.clear(preferences);
        assertNull(TokenStore.get(preferences));
    }
}
