package tn.fsm.covoitfsm.data.model;

/**
 * Téléphone du conducteur attaché à un trajet —
 * {@code trajets/{trajetId}/prive/contact} (décision D7).
 *
 * <p>Le champ {@code conducteurId} paraît redondant : le trajet parent le
 * porte déjà. Il est pourtant nécessaire, et pour une raison qui ne se devine
 * pas. Dans un {@code WriteBatch}, chaque écriture est évaluée par les règles
 * contre l'état <b>antérieur</b> au lot. Au moment où la règle de ce document
 * s'exécute, le trajet parent n'existe pas encore : un
 * {@code get(/trajets/{id})} échouerait systématiquement. En portant
 * {@code conducteurId}, le document se valide tout seul.
 */
public class ContactTrajet {

    private String conducteurId;
    private String telephoneConducteur;

    public ContactTrajet() {
        // Requis par Firestore.
    }

    public ContactTrajet(String conducteurId, String telephoneConducteur) {
        this.conducteurId = conducteurId;
        this.telephoneConducteur = telephoneConducteur;
    }

    public String getConducteurId() {
        return conducteurId;
    }

    public void setConducteurId(String conducteurId) {
        this.conducteurId = conducteurId;
    }

    public String getTelephoneConducteur() {
        return telephoneConducteur;
    }

    public void setTelephoneConducteur(String telephoneConducteur) {
        this.telephoneConducteur = telephoneConducteur;
    }
}
