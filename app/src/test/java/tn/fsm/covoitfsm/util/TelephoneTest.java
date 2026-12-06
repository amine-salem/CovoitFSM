package tn.fsm.covoitfsm.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * Ce qui arrive de Firestore n'a pas de forme garantie : le numéro a été tapé
 * à la main dans l'écran de profil.
 */
public class TelephoneTest {

    @Test
    public void separateurs_retires() {
        assertEquals("12345678", Telephone.numeroAppelable("12 345 678"));
        assertEquals("12345678", Telephone.numeroAppelable("12.345.678"));
        assertEquals("12345678", Telephone.numeroAppelable("12-345-678"));
        assertEquals("12345678", Telephone.numeroAppelable(" 12345678 "));
    }

    @Test
    public void indicatif_international_conserve() {
        assertEquals("+21612345678", Telephone.numeroAppelable("+216 12 345 678"));
        assertEquals("+21612345678", Telephone.numeroAppelable("+216-12-345-678"));
    }

    @Test
    public void rien_d_appelable_donne_null() {
        assertNull(Telephone.numeroAppelable(null));
        assertNull(Telephone.numeroAppelable(""));
        assertNull(Telephone.numeroAppelable("   "));
        assertNull(Telephone.numeroAppelable("+"));
        assertNull(Telephone.numeroAppelable("pas un numéro"));
    }

    @Test
    public void plus_mal_place_disparait() {
        // Un + au milieu ne veut rien dire : il ne doit pas se retrouver dans
        // l'URI tel:, où il changerait le numéro composé.
        assertEquals("12345678", Telephone.numeroAppelable("12+345678"));
    }
}
