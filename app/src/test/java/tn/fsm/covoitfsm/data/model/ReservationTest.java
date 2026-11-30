package tn.fsm.covoitfsm.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

/**
 * Vérifie la décision D8 : l'identifiant d'une réservation est déterministe.
 *
 * <p>Deux propriétés comptent, et la règle de sécurité dépend des deux :
 * le même couple (trajet, passager) donne toujours le même identifiant — donc
 * une double réservation écrirait deux fois le même document — et deux couples
 * différents donnent des identifiants différents.
 */
public class ReservationTest {

    @Test
    public void construireId_estStableDansLeTemps() {
        String premier = Reservation.construireId("trajet123", "passagerABC");
        String second = Reservation.construireId("trajet123", "passagerABC");
        assertEquals(premier, second);
        assertEquals("trajet123_passagerABC", premier);
    }

    @Test
    public void construireId_distinguePassagersEtTrajets() {
        String a = Reservation.construireId("trajet1", "passager1");
        String b = Reservation.construireId("trajet1", "passager2");
        String c = Reservation.construireId("trajet2", "passager1");

        assertNotEquals(a, b);
        assertNotEquals(a, c);
        assertNotEquals(b, c);
    }

    @Test
    public void statut_estCompareParValeur() {
        Reservation r = new Reservation();
        r.setStatut(new String("confirmée"));
        assertEquals(true, r.estConfirmee());
        assertEquals(false, r.estAnnulee());
    }
}
