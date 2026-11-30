package tn.fsm.covoitfsm.data.model;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Date;

/**
 * Vérifie la décision D11 : « terminé » n'est jamais stocké, il se déduit de
 * {@code dateHeure}. Comme rien ni personne n'écrit ce statut, cette logique
 * dérivée est la seule chose qui empêche un trajet déjà parti d'apparaître
 * comme réservable.
 */
public class TrajetTest {

    private static final long UNE_HEURE = 3600L * 1000L;

    private static Trajet trajet(String statut, Date dateHeure, int placesRestantes) {
        Trajet t = new Trajet();
        t.setStatut(statut);
        t.setDateHeure(dateHeure);
        t.setPlacesRestantes(placesRestantes);
        return t;
    }

    @Test
    public void estTermine_vraiUniquementApresLHeureDeDepart() {
        Date maintenant = new Date();
        Date passe = new Date(maintenant.getTime() - UNE_HEURE);
        Date futur = new Date(maintenant.getTime() + UNE_HEURE);

        assertTrue(trajet(Trajet.STATUT_ACTIF, passe, 3).estTermine(maintenant));
        assertFalse(trajet(Trajet.STATUT_ACTIF, futur, 3).estTermine(maintenant));
    }

    @Test
    public void estReservable_exigeActifNonPartiEtUnePlace() {
        Date maintenant = new Date();
        Date futur = new Date(maintenant.getTime() + UNE_HEURE);
        Date passe = new Date(maintenant.getTime() - UNE_HEURE);

        assertTrue(trajet(Trajet.STATUT_ACTIF, futur, 1).estReservable(maintenant));

        // Chaque condition prise isolément doit suffire à refuser.
        assertFalse(trajet(Trajet.STATUT_ANNULE, futur, 1).estReservable(maintenant));
        assertFalse(trajet(Trajet.STATUT_ACTIF, passe, 1).estReservable(maintenant));
        assertFalse(trajet(Trajet.STATUT_ACTIF, futur, 0).estReservable(maintenant));
    }

    @Test
    public void statut_estCompareParValeurPasParReference() {
        // Firestore renvoie des chaînes construites à l'exécution : une
        // comparaison avec == passerait les tests et échouerait en production.
        Trajet t = trajet(new String("actif"), new Date(), 1);
        assertTrue(t.estActif());
        assertFalse(t.estAnnule());
    }
}
