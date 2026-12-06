package tn.fsm.covoitfsm.util;

import androidx.annotation.Nullable;

/**
 * Préparation d'un numéro pour le composeur téléphonique (F10).
 *
 * <p>Pourquoi une classe à part, et pas deux lignes dans l'Activity : un
 * numéro arrive de Firestore tel que son propriétaire l'a tapé —
 * {@code « +216 12 345 678 »}, {@code « 12.345.678 »}. Le schéma {@code tel:}
 * n'accepte pas n'importe quoi, et surtout : une Activity ne se teste pas sans
 * appareil. Ici c'est du Java pur, donc vérifiable par un test unitaire — la
 * même raison qui fait que {@link Validation} ne dépend pas d'Android.
 *
 * <p>On ne valide rien : {@link Validation#telephoneValide(String)} s'en charge
 * à la saisie. Ce numéro-ci a déjà été accepté et stocké ; le refuser
 * maintenant priverait l'utilisateur d'un appel pour une mise en forme.
 */
public final class Telephone {

    private Telephone() {
        // Classe utilitaire : jamais instanciée.
    }

    /**
     * Le numéro réduit à ce qu'un composeur comprend, ou {@code null} s'il n'y
     * a rien d'appelable.
     *
     * <p>Les séparateurs sont retirés — mêmes caractères que
     * {@link Validation#telephoneValide(String)}, pour que les deux classes ne
     * divergent pas. Un {@code +} initial est conservé, lui : il porte
     * l'indicatif international et le perdre rendrait le numéro inappelable
     * depuis l'étranger. Un {@code +} ailleurs dans la chaîne n'a aucun sens
     * et disparaît.
     *
     * @param brut le numéro tel qu'il est stocké, éventuellement {@code null}
     */
    @Nullable
    public static String numeroAppelable(@Nullable String brut) {
        if (brut == null) {
            return null;
        }
        String nettoye = brut.trim();
        boolean international = nettoye.startsWith("+");
        String chiffres = nettoye.replaceAll("[^0-9]", "");
        if (chiffres.isEmpty()) {
            return null;
        }
        return international ? "+" + chiffres : chiffres;
    }
}
