package tn.fsm.covoitfsm.data.firestore;

import androidx.annotation.Nullable;

/**
 * Ce que la couche données renvoie pour une lecture Firestore.
 *
 * <p>Pourquoi ce n'est pas {@code Resource} : {@code Resource} vit dans
 * {@code ui.common} et transporte un identifiant {@code R.string}, c'est-à-dire
 * un choix d'affichage. Si la couche données l'utilisait, elle dépendrait de
 * l'interface — exactement l'inverse du sens des dépendances décrit dans
 * ARCHITECTURE.md. Un repository ne doit pas décider quel texte français
 * l'utilisateur verra.
 *
 * <p>{@code Reponse} reste donc neutre : des données, une absence, ou une
 * exception brute. C'est le ViewModel qui traduit en {@code Resource}.
 *
 * <p>Les trois états sont distincts à dessein. {@link Etat#ABSENT} n'est pas
 * une erreur : un document qui n'existe pas est une réponse parfaitement
 * valide, et c'est précisément ainsi qu'on détecte un compte dont le profil
 * manque (cas resté ouvert au Milestone 3).
 *
 * @param <T> le type du modèle lu
 */
public final class Reponse<T> {

    public enum Etat { PRESENT, ABSENT, ERREUR }

    private final Etat etat;
    @Nullable private final T donnees;
    @Nullable private final Exception erreur;

    private Reponse(Etat etat, @Nullable T donnees, @Nullable Exception erreur) {
        this.etat = etat;
        this.donnees = donnees;
        this.erreur = erreur;
    }

    public static <T> Reponse<T> present(T donnees) {
        return new Reponse<>(Etat.PRESENT, donnees, null);
    }

    public static <T> Reponse<T> absent() {
        return new Reponse<>(Etat.ABSENT, null, null);
    }

    public static <T> Reponse<T> erreur(Exception erreur) {
        return new Reponse<>(Etat.ERREUR, null, erreur);
    }

    public Etat getEtat() {
        return etat;
    }

    @Nullable
    public T getDonnees() {
        return donnees;
    }

    @Nullable
    public Exception getErreur() {
        return erreur;
    }

    public boolean estPresent() {
        return etat == Etat.PRESENT;
    }

    public boolean estAbsent() {
        return etat == Etat.ABSENT;
    }

    public boolean estErreur() {
        return etat == Etat.ERREUR;
    }
}
