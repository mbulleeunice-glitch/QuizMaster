package cm.supptic.quizmaster.util;

/**
 * Machine d'état pure de la disponibilité du backend (testable sans Android).
 *
 * États affichés : VERIFICATION (gris), ACTIF (vert), REVEIL (orange),
 * HORS_SERVICE (rouge) et PAS_DE_CONNEXION (absence d'Internet, distincte
 * d'une panne serveur). Les délais entre tentatives croissent (backoff),
 * avec un nombre maximal de tentatives rapprochées avant HORS_SERVICE.
 */
public final class ServerAvailability {

    public enum State {
        VERIFICATION,
        ACTIF,
        REVEIL,
        HORS_SERVICE,
        PAS_DE_CONNEXION
    }

    /** Nombre maximal de tentatives rapprochées avant de conclure « hors service ». */
    public static final int MAX_TENTATIVES_RAPPROCHEES = 5;

    private State current = State.VERIFICATION;
    private int consecutiveFailures = 0;

    public synchronized State state() {
        return current;
    }

    public synchronized int consecutiveFailures() {
        return consecutiveFailures;
    }

    public synchronized void reset() {
        current = State.VERIFICATION;
        consecutiveFailures = 0;
    }

    /** Le serveur a répondu (toute réponse HTTP prouve qu'il est joignable). */
    public synchronized State onSuccess() {
        consecutiveFailures = 0;
        current = State.ACTIF;
        return current;
    }

    /**
     * Délai dépassé ou réponse 502/503 : le service gratuit est vraisemblablement
     * en cours de réveil. Après plusieurs échecs rapprochés, on conclut au hors service.
     */
    public synchronized State onSlowOrUnavailable() {
        consecutiveFailures++;
        current = consecutiveFailures >= MAX_TENTATIVES_RAPPROCHEES
                ? State.HORS_SERVICE : State.REVEIL;
        return current;
    }

    /** Échec réseau alors que l'appareil n'a pas de connexion Internet. */
    public synchronized State onNoNetwork() {
        current = State.PAS_DE_CONNEXION;
        return current;
    }

    /** Délai (secondes) avant la prochaine vérification, selon l'état courant. */
    public static long delayBeforeNextCheck(State state, int failures) {
        switch (state) {
            case ACTIF:
                return 0; // pas de sondage permanent quand tout va bien
            case PAS_DE_CONNEXION:
                return 30;
            case HORS_SERVICE:
                return 60;
            case REVEIL:
            case VERIFICATION:
            default:
                if (failures <= 1) return 3;
                if (failures == 2) return 6;
                if (failures == 3) return 12;
                if (failures == 4) return 25;
                return 60;
        }
    }
}
