package tn.fsm.covoitfsm.ui.common;

import androidx.annotation.Nullable;

import java.util.Collection;

/**
 * État d'une opération asynchrone, tel qu'un écran doit l'afficher.
 *
 * <p>Décision D3 : sans cette classe, chaque écran porterait trois booléens
 * dispersés (chargement, succès, erreur) plus une chaîne d'erreur nullable, et
 * ces états finiraient par se contredire — par exemple « chargement » et
 * « erreur » vrais en même temps. Ici un seul champ {@link Etat} fait foi, donc
 * l'incohérence est impossible à représenter.
 *
 * <p>Classe immuable : une fois construite, elle ne change plus. C'est ce qui
 * permet de la publier sans risque depuis un {@code LiveData}.
 *
 * @param <T> le type de données transporté en cas de succès
 */
public final class Resource<T> {

    public enum Etat { CHARGEMENT, SUCCES, ERREUR }

    private final Etat etat;
    @Nullable private final T donnees;
    @Nullable private final String messageErreur;

    // Constructeur privé : on passe obligatoirement par les fabriques
    // ci-dessous, qui garantissent des combinaisons cohérentes.
    private Resource(Etat etat, @Nullable T donnees, @Nullable String messageErreur) {
        this.etat = etat;
        this.donnees = donnees;
        this.messageErreur = messageErreur;
    }

    public static <T> Resource<T> chargement() {
        return new Resource<>(Etat.CHARGEMENT, null, null);
    }

    public static <T> Resource<T> succes(@Nullable T donnees) {
        return new Resource<>(Etat.SUCCES, donnees, null);
    }

    public static <T> Resource<T> erreur(String messageErreur) {
        return new Resource<>(Etat.ERREUR, null, messageErreur);
    }

    public Etat getEtat() {
        return etat;
    }

    @Nullable
    public T getDonnees() {
        return donnees;
    }

    @Nullable
    public String getMessageErreur() {
        return messageErreur;
    }

    public boolean estChargement() {
        return etat == Etat.CHARGEMENT;
    }

    public boolean estSucces() {
        return etat == Etat.SUCCES;
    }

    public boolean estErreur() {
        return etat == Etat.ERREUR;
    }

    /**
     * Succès dont le contenu est absent ou vide : c'est l'état « vide » d'un
     * écran (« Aucun trajet trouvé »), à distinguer d'une erreur. Une recherche
     * sans résultat a parfaitement fonctionné.
     */
    public boolean estVide() {
        if (etat != Etat.SUCCES) {
            return false;
        }
        if (donnees == null) {
            return true;
        }
        return donnees instanceof Collection && ((Collection<?>) donnees).isEmpty();
    }
}
