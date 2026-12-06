package tn.fsm.covoitfsm.data.model;

import com.google.firebase.firestore.DocumentId;

import java.util.Date;

/**
 * La réservation d'une place — document
 * {@code reservations/{trajetId}_{passagerId}}.
 *
 * <p>L'identifiant est <b>déterministe</b> (décision D8) et non auto-généré.
 * Raison : les règles de sécurité Firestore ne savent pas exécuter de requête,
 * seulement vérifier un chemin exact avec {@code exists()}. Sans cet
 * identifiant calculable, la règle qui protège le téléphone du conducteur
 * serait inexprimable. Effet de bord gratuit : une double réservation du même
 * passager sur le même trajet devient impossible, puisque les deux écritures
 * viseraient le même document.
 *
 * <p>C'est aussi ce document qui porte le téléphone du passager : il n'est
 * lisible que par ce passager et par le conducteur du trajet, donc l'exigence
 * « téléphone visible seulement après réservation » tient sans masquage côté
 * interface (D7).
 */
public class Reservation {

    public static final String STATUT_CONFIRMEE = "confirmée";
    public static final String STATUT_ANNULEE = "annulée";

    /** Séparateur de l'identifiant composé. Aucun uid Firebase ni identifiant
     *  de document généré par Firestore ne contient ce caractère, donc la
     *  décomposition reste non ambiguë. */
    private static final String SEPARATEUR = "_";

    /**
     * Alimenté depuis le nom du document. Ici l'annotation évite une
     * incohérence particulièrement vicieuse : l'identifiant portant déjà
     * {@code trajetId} et {@code passagerId}, un champ {@code id} écrit à part
     * pourrait contredire le nom du document, et la règle de sécurité ne
     * regarde que le nom.
     */
    @DocumentId
    private String id;

    private String trajetId;
    private String passagerId;

    /**
     * Le conducteur du trajet, recopié ici à la création.
     *
     * <p>C'est une <b>duplication assumée</b> : l'information vit déjà dans le
     * trajet. Elle est nécessaire parce que le conducteur liste ses passagers
     * avec {@code where trajetId == X}, et qu'une règle de sécurité ne sait pas
     * requêter. Sans ce champ, la règle de lecture devrait faire un
     * {@code get()} sur le trajet pour <b>chaque</b> document renvoyé — or
     * Firestore plafonne les accès documentaires d'une règle à 10 pour une
     * lecture simple et à 20 pour une requête entière. Au-delà, la requête
     * n'est pas ralentie : elle <b>échoue</b>.
     *
     * <p>La règle de création impose
     * {@code conducteurId == trajet.conducteurId}, donc un passager ne peut pas
     * y écrire n'importe quoi. Même motif que {@code ContactTrajet.conducteurId}.
     */
    private String conducteurId;

    private String statut;
    private Date dateReservation;
    private String telephonePassager;

    public Reservation() {
        // Requis par Firestore.
    }

    /**
     * Construit l'identifiant déterministe du document de réservation.
     * Un seul endroit le calcule, pour que la règle de sécurité et le code
     * client ne puissent jamais diverger.
     */
    public static String construireId(String trajetId, String passagerId) {
        return trajetId + SEPARATEUR + passagerId;
    }

    public boolean estConfirmee() {
        return STATUT_CONFIRMEE.equals(statut);
    }

    public boolean estAnnulee() {
        return STATUT_ANNULEE.equals(statut);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTrajetId() {
        return trajetId;
    }

    public void setTrajetId(String trajetId) {
        this.trajetId = trajetId;
    }

    public String getPassagerId() {
        return passagerId;
    }

    public void setPassagerId(String passagerId) {
        this.passagerId = passagerId;
    }

    public String getConducteurId() {
        return conducteurId;
    }

    public void setConducteurId(String conducteurId) {
        this.conducteurId = conducteurId;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public Date getDateReservation() {
        return dateReservation;
    }

    public void setDateReservation(Date dateReservation) {
        this.dateReservation = dateReservation;
    }

    public String getTelephonePassager() {
        return telephonePassager;
    }

    public void setTelephonePassager(String telephonePassager) {
        this.telephonePassager = telephonePassager;
    }
}
