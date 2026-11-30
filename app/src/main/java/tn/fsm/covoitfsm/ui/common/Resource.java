package tn.fsm.covoitfsm.ui.common;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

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
 * <p>L'erreur est transportée par un <b>identifiant de ressource</b>
 * ({@code R.string.…}) et non par un texte déjà formé. C'est ce qui permet au
 * ViewModel de décider QUELLE erreur afficher sans jamais détenir de
 * {@code Context} : il ne manipule qu'un entier, et c'est l'Activity qui
 * traduit. Un ViewModel qui garde un Context fuit l'Activity et devient
 * intestable.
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
    @StringRes private final int messageErreur;
    @Nullable private final String detailTechnique;

    private Resource(Etat etat,
                     @Nullable T donnees,
                     @StringRes int messageErreur,
                     @Nullable String detailTechnique) {
        this.etat = etat;
        this.donnees = donnees;
        this.messageErreur = messageErreur;
        this.detailTechnique = detailTechnique;
    }

    public static <T> Resource<T> chargement() {
        return new Resource<>(Etat.CHARGEMENT, null, 0, null);
    }

    public static <T> Resource<T> succes(@Nullable T donnees) {
        return new Resource<>(Etat.SUCCES, donnees, 0, null);
    }

    public static <T> Resource<T> erreur(@StringRes int messageErreur) {
        return new Resource<>(Etat.ERREUR, null, messageErreur, null);
    }

    /**
     * @param detailTechnique message brut de l'exception, destiné aux logs
     *                        uniquement — jamais affiché : il est en anglais et
     *                        peut révéler des détails d'implémentation.
     */
    public static <T> Resource<T> erreur(@StringRes int messageErreur,
                                         @Nullable String detailTechnique) {
        return new Resource<>(Etat.ERREUR, null, messageErreur, detailTechnique);
    }

    public Etat getEtat() {
        return etat;
    }

    @Nullable
    public T getDonnees() {
        return donnees;
    }

    @StringRes
    public int getMessageErreur() {
        return messageErreur;
    }

    @Nullable
    public String getDetailTechnique() {
        return detailTechnique;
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
