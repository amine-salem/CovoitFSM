package tn.fsm.covoitfsm.data.model;

import com.google.firebase.firestore.DocumentId;

import java.util.Date;

/**
 * Un trajet publié par un conducteur — document {@code trajets/{id}}.
 *
 * <p>Le téléphone du conducteur n'est pas ici : il est copié par le conducteur
 * lui-même dans {@code trajets/{id}/prive/contact} à la publication (D7). Ce
 * document-ci est lisible par tout étudiant connecté, puisque F4 impose de
 * pouvoir chercher parmi les trajets.
 */
public class Trajet {

    /** Valeurs autorisées pour {@link #statut}. Voir D11 : « terminé » n'est
     *  jamais stocké, il se déduit de {@link #dateHeure}. */
    public static final String STATUT_ACTIF = "actif";
    public static final String STATUT_ANNULE = "annulé";

    /** Alimenté depuis le nom du document, jamais écrit comme champ. */
    @DocumentId
    private String id;

    private String conducteurId;
    private String villeDepart;
    private String villeArrivee;
    private Date dateHeure;
    private int placesTotal;

    /**
     * Écrit UNIQUEMENT par la transaction de réservation / d'annulation.
     * Aucun écran ne met ce champ à jour directement : c'est la condition pour
     * que l'invariant « placesRestantes = placesTotal - réservations
     * confirmées » tienne même avec deux passagers simultanés.
     */
    private int placesRestantes;

    private double prixParPlace;
    private String pointRencontre;
    private String statut;

    public Trajet() {
        // Requis par Firestore.
    }

    public boolean estActif() {
        return STATUT_ACTIF.equals(statut);
    }

    public boolean estAnnule() {
        return STATUT_ANNULE.equals(statut);
    }

    /**
     * Décision D11 : sans serveur ni tâche planifiée, rien ne peut écrire
     * « terminé » au moment où l'heure de départ passe. L'état est donc
     * calculé, jamais stocké.
     *
     * @param maintenant l'instant de référence, passé en paramètre plutôt que
     *                   lu via {@code new Date()} pour que la méthode reste
     *                   testable sans dépendre de l'horloge réelle
     */
    public boolean estTermine(Date maintenant) {
        return dateHeure != null && dateHeure.before(maintenant);
    }

    /** Un trajet réservable est actif, pas encore parti, et a une place libre. */
    public boolean estReservable(Date maintenant) {
        return estActif() && !estTermine(maintenant) && placesRestantes > 0;
    }

    /**
     * Un trajet annulable par son conducteur (F9) est actif et pas encore
     * parti.
     *
     * <p>Pas de condition sur les places : un trajet complet s'annule comme un
     * trajet vide — c'est même le cas où l'annulation compte le plus, puisque
     * des passagers attendent.
     *
     * <p>Annuler un trajet déjà parti serait au mieux sans objet, au pire
     * mensonger : le voyage a eu lieu. Les règles ne l'interdisent pas (elles
     * ne comparent pas l'heure à l'update), donc c'est bien ici que cette
     * limite se pose, et c'est pourquoi elle est testée.
     *
     * @param maintenant l'instant de référence, passé en paramètre pour que la
     *                   méthode reste testable sans dépendre de l'horloge
     */
    public boolean estAnnulable(Date maintenant) {
        return estActif() && !estTermine(maintenant);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getConducteurId() {
        return conducteurId;
    }

    public void setConducteurId(String conducteurId) {
        this.conducteurId = conducteurId;
    }

    public String getVilleDepart() {
        return villeDepart;
    }

    public void setVilleDepart(String villeDepart) {
        this.villeDepart = villeDepart;
    }

    public String getVilleArrivee() {
        return villeArrivee;
    }

    public void setVilleArrivee(String villeArrivee) {
        this.villeArrivee = villeArrivee;
    }

    public Date getDateHeure() {
        return dateHeure;
    }

    public void setDateHeure(Date dateHeure) {
        this.dateHeure = dateHeure;
    }

    public int getPlacesTotal() {
        return placesTotal;
    }

    public void setPlacesTotal(int placesTotal) {
        this.placesTotal = placesTotal;
    }

    public int getPlacesRestantes() {
        return placesRestantes;
    }

    public void setPlacesRestantes(int placesRestantes) {
        this.placesRestantes = placesRestantes;
    }

    public double getPrixParPlace() {
        return prixParPlace;
    }

    public void setPrixParPlace(double prixParPlace) {
        this.prixParPlace = prixParPlace;
    }

    public String getPointRencontre() {
        return pointRencontre;
    }

    public void setPointRencontre(String pointRencontre) {
        this.pointRencontre = pointRencontre;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }
}
