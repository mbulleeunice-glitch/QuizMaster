package cm.supptic.quizmaster.util;

import static org.junit.Assert.assertEquals;

import cm.supptic.quizmaster.util.ServerAvailability.State;
import org.junit.Test;

/** Transitions de l'indicateur de disponibilité du backend (logique pure). */
public class ServerAvailabilityTest {

    @Test public void departEnVerificationPuisActif() {
        ServerAvailability machine = new ServerAvailability();
        assertEquals(State.VERIFICATION, machine.state());
        assertEquals(State.ACTIF, machine.onSuccess());
        assertEquals(0, machine.consecutiveFailures());
    }

    @Test public void echecsRapprochesVersReveilPuisHorsService() {
        ServerAvailability machine = new ServerAvailability();
        assertEquals(State.REVEIL, machine.onSlowOrUnavailable());
        assertEquals(State.REVEIL, machine.onSlowOrUnavailable());
        machine.onSlowOrUnavailable();
        machine.onSlowOrUnavailable();
        assertEquals(State.HORS_SERVICE, machine.onSlowOrUnavailable());
        assertEquals(ServerAvailability.MAX_TENTATIVES_RAPPROCHEES, machine.consecutiveFailures());
    }

    @Test public void succesApresEchecsReinitialise() {
        ServerAvailability machine = new ServerAvailability();
        machine.onSlowOrUnavailable();
        machine.onSlowOrUnavailable();
        assertEquals(State.ACTIF, machine.onSuccess());
        assertEquals(State.REVEIL, machine.onSlowOrUnavailable());
    }

    @Test public void pasDeReseauEstDistinctDuHorsService() {
        ServerAvailability machine = new ServerAvailability();
        assertEquals(State.PAS_DE_CONNEXION, machine.onNoNetwork());
        assertEquals(State.ACTIF, machine.onSuccess());
    }

    @Test public void delaisProgressifs() {
        assertEquals(3, ServerAvailability.delayBeforeNextCheck(State.REVEIL, 1));
        assertEquals(6, ServerAvailability.delayBeforeNextCheck(State.REVEIL, 2));
        assertEquals(12, ServerAvailability.delayBeforeNextCheck(State.REVEIL, 3));
        assertEquals(25, ServerAvailability.delayBeforeNextCheck(State.REVEIL, 4));
        assertEquals(60, ServerAvailability.delayBeforeNextCheck(State.HORS_SERVICE, 9));
        assertEquals(30, ServerAvailability.delayBeforeNextCheck(State.PAS_DE_CONNEXION, 0));
        assertEquals(0, ServerAvailability.delayBeforeNextCheck(State.ACTIF, 0));
    }
}
