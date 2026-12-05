package tn.fsm.covoitfsm.util;

import androidx.annotation.Nullable;

import java.util.Date;
import java.util.regex.Pattern;

/**
 * Règles de validation des saisies (cahier des charges, besoins non
 * fonctionnels).
 *
 * <p><b>Cette classe n'est PAS une sécurité.</b> Elle existe pour que
 * l'utilisateur ait une erreur immédiate en français au lieu d'un aller-retour
 * réseau. N'importe qui peut la contourner : le SDK Firebase est une
 * bibliothèque publique, une vingtaine de lignes suffisent pour écrire dans
 * Firestore sans passer par notre interface. Les mêmes règles sont donc
 * réimposées dans les security rules, qui s'exécutent chez Google (Milestone
 * 10).
 *
 * <p>Deux choix de conception importants :
 * <ul>
 *   <li>Aucune dépendance Android. En particulier on n'utilise pas
 *       {@code android.util.Patterns.EMAIL_ADDRESS}, qui ne fonctionne pas
 *       dans un test unitaire JVM : le framework Android n'y est pas chargé et
 *       la constante vaut {@code null}. Une expression régulière ordinaire
 *       rend la classe testable sans émulateur.</li>
 *   <li>L'instant courant est toujours passé en paramètre, jamais lu via
 *       {@code new Date()}. Une méthode qui lit l'horloge est impossible à
 *       tester de façon reproductible.</li>
 * </ul>
 *
 * <p>Les méthodes renvoient un booléen plutôt qu'un message : les textes
 * français vivent dans {@code res/values/erreurs.xml}, donc cette classe n'a
 * pas besoin d'un {@code Context} et reste du Java pur.
 */
public final class Validation {

    public static final int PLACES_MIN = 1;
    public static final int PLACES_MAX = 6;

    /**
     * Longueur minimale du mot de passe. Firebase Authentication refuse en
     * dessous de 6 caractères ; on contrôle donc la même limite côté client
     * pour éviter un aller-retour réseau dont le seul résultat serait un
     * message d'erreur en anglais.
     */
    public static final int MOT_DE_PASSE_MIN = 6;

    /** Un numéro tunisien compte 8 chiffres. */
    private static final int LONGUEUR_TELEPHONE = 8;

    private static final Pattern MOTIF_EMAIL =
            Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");

    private static final Pattern MOTIF_CHIFFRES = Pattern.compile("^\\d+$");

    private Validation() {
        // Classe utilitaire : jamais instanciée.
    }

    /**
     * Bornes du nom. Elles doivent rester IDENTIQUES à celles de
     * {@code firestore.rules} (« nom.size() >= 3 && nom.size() <= 60 ») :
     * si le client est plus permissif que les règles, l'utilisateur reçoit un
     * refus serveur incompréhensible au lieu d'une erreur claire ; s'il est
     * plus strict, on interdit des noms que la base accepterait.
     */
    public static final int NOM_MIN = 3;
    public static final int NOM_MAX = 60;

    /** Nom complet accepté par les règles de sécurité. */
    public static boolean nomValide(String nom) {
        if (!champRempli(nom)) {
            return false;
        }
        int longueur = nom.trim().length();
        return longueur >= NOM_MIN && longueur <= NOM_MAX;
    }

    /** Champ obligatoire : ni nul, ni vide, ni uniquement des espaces. */
    public static boolean champRempli(String valeur) {
        return valeur != null && !valeur.trim().isEmpty();
    }

    public static boolean emailValide(String email) {
        return champRempli(email) && MOTIF_EMAIL.matcher(email.trim()).matches();
    }

    /**
     * Accepte {@code 12345678}, {@code +216 12 345 678}, {@code 00216...} et
     * les séparateurs courants. On ne restreint pas le préfixe à une liste
     * d'opérateurs : les plans de numérotation changent, et rejeter le numéro
     * valide d'un utilisateur est pire que d'en accepter un improbable.
     */
    public static boolean telephoneValide(String telephone) {
        if (!champRempli(telephone)) {
            return false;
        }
        String chiffres = telephone.replaceAll("[\\s.\\-()]", "");
        if (chiffres.startsWith("+216")) {
            chiffres = chiffres.substring(4);
        } else if (chiffres.startsWith("00216")) {
            chiffres = chiffres.substring(5);
        }
        return chiffres.length() == LONGUEUR_TELEPHONE
                && MOTIF_CHIFFRES.matcher(chiffres).matches();
    }

    /**
     * La date de départ doit être dans le futur.
     *
     * @param maintenant instant de référence, injecté pour rester testable
     */
    public static boolean dateFuture(Date date, Date maintenant) {
        return date != null && maintenant != null && date.after(maintenant);
    }

    /** Entre 1 et 6 places, bornes incluses. */
    public static boolean nombrePlacesValide(int places) {
        return places >= PLACES_MIN && places <= PLACES_MAX;
    }

    /**
     * Mot de passe acceptable par Firebase. On ne vérifie que la longueur :
     * imposer des règles de complexité à un projet étudiant ajouterait de la
     * friction sans gain réel, et Firebase refuse déjà les mots de passe
     * compromis les plus courants.
     */
    public static boolean motDePasseValide(String motDePasse) {
        return motDePasse != null && motDePasse.length() >= MOT_DE_PASSE_MIN;
    }

    /**
     * Convertit un champ texte en entier, ou {@code null} si ce n'en est pas
     * un. Une saisie non numérique est une erreur de validation, pas une
     * exception à laisser remonter.
     */
    @Nullable
    public static Integer nombreEntier(String valeur) {
        if (!champRempli(valeur)) {
            return null;
        }
        try {
            return Integer.valueOf(valeur.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Convertit un champ texte en décimal.
     *
     * <p>La virgule est acceptée comme séparateur : c'est celui du clavier
     * français et tunisien, et {@code Double.valueOf} ne la comprend pas.
     * Refuser « 12,500 » serait une faute d'ergonomie déguisée en validation.
     */
    @Nullable
    public static Double nombreDecimal(String valeur) {
        if (!champRempli(valeur)) {
            return null;
        }
        try {
            return Double.valueOf(valeur.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Prix positif ou nul — un trajet gratuit est autorisé. */
    public static boolean prixValide(double prix) {
        return prix >= 0 && !Double.isNaN(prix) && !Double.isInfinite(prix);
    }

    /**
     * Les deux villes sont renseignées et différentes. Un trajet
     * Monastir -> Monastir n'a pas de sens et polluerait les recherches.
     */
    public static boolean villesValides(String villeDepart, String villeArrivee) {
        return champRempli(villeDepart)
                && champRempli(villeArrivee)
                && !villeDepart.trim().equalsIgnoreCase(villeArrivee.trim());
    }
}
