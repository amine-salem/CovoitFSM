package tn.fsm.covoitfsm.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Date;

/**
 * Tests unitaires de {@link Validation}.
 *
 * <p>Ils tournent sur la JVM du poste, sans émulateur et sans réseau, parce que
 * {@code Validation} ne dépend ni d'Android ni de Firebase. C'est précisément
 * l'intérêt d'avoir gardé cette classe pure : les règles métier se vérifient en
 * une seconde.
 *
 * <p>Les cas testés sont surtout des <b>bornes</b> (0 et 1 place, 6 et 7
 * places, prix 0 et -0,001). Les bugs vivent aux bornes, pas au milieu.
 */
public class ValidationTest {

    private static final long UNE_HEURE = 3600L * 1000L;

    // ---------------------------------------------------------------- champs

    @Test
    public void champRempli_refuseNulVideEtEspaces() {
        assertFalse(Validation.champRempli(null));
        assertFalse(Validation.champRempli(""));
        assertFalse(Validation.champRempli("   "));
    }

    @Test
    public void champRempli_accepteDuTexte() {
        assertTrue(Validation.champRempli("Monastir"));
        assertTrue(Validation.champRempli("  a  "));
    }

    // ------------------------------------------------------------------- nom

    @Test
    public void nomValide_accepteLesBornesDesReglesFirestore() {
        assertTrue(Validation.nomValide("Ali"));                       // 3, minimum
        assertTrue(Validation.nomValide("Mohamed Amine Salem"));
        assertTrue(Validation.nomValide(repeter("a", 60)));            // 60, maximum
    }

    @Test
    public void nomValide_refuseTropCourtOuTropLong() {
        assertFalse(Validation.nomValide("Al"));                       // 2
        assertFalse(Validation.nomValide(repeter("a", 61)));           // 61
        assertFalse(Validation.nomValide(null));
        // Les espaces ne comptent pas : " ab " fait 2 caracteres utiles.
        assertFalse(Validation.nomValide("  ab  "));
    }

    private static String repeter(String motif, int fois) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < fois; i++) {
            b.append(motif);
        }
        return b.toString();
    }

    // ----------------------------------------------------------------- email

    @Test
    public void emailValide_accepteUnEmailNormal() {
        assertTrue(Validation.emailValide("amine@fsm.rnu.tn"));
        assertTrue(Validation.emailValide("etudiant.test@gmail.com"));
    }

    @Test
    public void emailValide_refuseLesFormesIncompletes() {
        assertFalse(Validation.emailValide(null));
        assertFalse(Validation.emailValide("amine"));
        assertFalse(Validation.emailValide("amine@"));
        assertFalse(Validation.emailValide("@fsm.tn"));
        assertFalse(Validation.emailValide("amine@fsm"));
        assertFalse(Validation.emailValide("amine @fsm.tn"));
    }

    // ------------------------------------------------------------- téléphone

    @Test
    public void telephoneValide_accepteHuitChiffres() {
        assertTrue(Validation.telephoneValide("12345678"));
        assertTrue(Validation.telephoneValide("98 765 432"));
        assertTrue(Validation.telephoneValide("+216 98 765 432"));
        assertTrue(Validation.telephoneValide("0021698765432"));
    }

    @Test
    public void telephoneValide_refuseLesLongueursFausses() {
        assertFalse(Validation.telephoneValide(null));
        assertFalse(Validation.telephoneValide("1234567"));
        assertFalse(Validation.telephoneValide("123456789"));
        assertFalse(Validation.telephoneValide("1234567a"));
    }

    // ------------------------------------------------------------------ date

    @Test
    public void dateFuture_accepteUneDatePosterieure() {
        Date maintenant = new Date();
        Date dansUneHeure = new Date(maintenant.getTime() + UNE_HEURE);
        assertTrue(Validation.dateFuture(dansUneHeure, maintenant));
    }

    @Test
    public void dateFuture_refusePasseEtInstantPresent() {
        Date maintenant = new Date();
        Date ilYaUneHeure = new Date(maintenant.getTime() - UNE_HEURE);
        assertFalse(Validation.dateFuture(ilYaUneHeure, maintenant));
        // Exactement maintenant n'est pas « dans le futur ».
        assertFalse(Validation.dateFuture(maintenant, maintenant));
        assertFalse(Validation.dateFuture(null, maintenant));
    }

    // ---------------------------------------------------------------- places

    @Test
    public void nombrePlacesValide_accepteLesBornes() {
        assertTrue(Validation.nombrePlacesValide(1));
        assertTrue(Validation.nombrePlacesValide(6));
        assertTrue(Validation.nombrePlacesValide(3));
    }

    @Test
    public void nombrePlacesValide_refuseHorsBornes() {
        assertFalse(Validation.nombrePlacesValide(0));
        assertFalse(Validation.nombrePlacesValide(7));
        assertFalse(Validation.nombrePlacesValide(-1));
    }

    // ------------------------------------------------------------------ prix

    @Test
    public void prixValide_accepteZeroEtPositif() {
        assertTrue(Validation.prixValide(0));
        assertTrue(Validation.prixValide(5.5));
    }

    @Test
    public void prixValide_refuseNegatifEtNonNombre() {
        assertFalse(Validation.prixValide(-0.001));
        assertFalse(Validation.prixValide(Double.NaN));
        assertFalse(Validation.prixValide(Double.POSITIVE_INFINITY));
    }

    // -------------------------------------------------- conversion de saisie

    @Test
    public void nombreEntier_convertitOuRefuse() {
        assertEquals(Integer.valueOf(4), Validation.nombreEntier("4"));
        assertEquals(Integer.valueOf(4), Validation.nombreEntier("  4 "));
        assertNull(Validation.nombreEntier(""));
        assertNull(Validation.nombreEntier(null));
        assertNull(Validation.nombreEntier("quatre"));
        assertNull(Validation.nombreEntier("4.5"));
    }

    @Test
    public void nombreDecimal_accepteLaVirguleFrancaise() {
        // Le clavier francais et tunisien produit une virgule, et
        // Double.valueOf ne la comprend pas : refuser « 12,500 » serait une
        // faute d'ergonomie deguisee en validation.
        assertEquals(12.5, Validation.nombreDecimal("12,5"), 0.0001);
        assertEquals(12.5, Validation.nombreDecimal("12.5"), 0.0001);
        assertEquals(0.0, Validation.nombreDecimal("0"), 0.0001);
    }

    @Test
    public void nombreDecimal_refuseCeQuiNEstPasUnNombre() {
        assertNull(Validation.nombreDecimal(""));
        assertNull(Validation.nombreDecimal(null));
        assertNull(Validation.nombreDecimal("gratuit"));
        assertNull(Validation.nombreDecimal("12,5,5"));
    }

    // ---------------------------------------------------------------- villes

    @Test
    public void villesValides_accepteDeuxVillesDifferentes() {
        assertTrue(Validation.villesValides("Monastir", "Sfax"));
    }

    @Test
    public void villesValides_refuseVillesIdentiquesOuManquantes() {
        assertFalse(Validation.villesValides("Monastir", "Monastir"));
        assertFalse(Validation.villesValides("Monastir", "monastir"));
        assertFalse(Validation.villesValides("Monastir", " Monastir "));
        assertFalse(Validation.villesValides("", "Sfax"));
        assertFalse(Validation.villesValides("Monastir", null));
    }
}
