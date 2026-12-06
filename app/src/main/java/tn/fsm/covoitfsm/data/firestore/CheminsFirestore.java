package tn.fsm.covoitfsm.data.firestore;

/**
 * Les chemins Firestore, écrits une seule fois.
 *
 * <p>Pourquoi des constantes plutôt que des littéraux disséminés : une faute de
 * frappe dans {@code "trajets"} ne provoque aucune erreur de compilation ni
 * d'exécution côté Firestore — la collection « trajet » serait simplement créée
 * à la volée et resterait vide. Ce genre de bug se cherche longtemps. Avec des
 * constantes, le compilateur le refuse.
 *
 * <p>Nommée {@code CheminsFirestore} et non {@code Collections} pour ne pas
 * entrer en collision avec {@link java.util.Collections}, qu'on importe
 * couramment.
 */
public final class CheminsFirestore {

    public static final String USERS = "users";
    public static final String TRAJETS = "trajets";
    public static final String RESERVATIONS = "reservations";

    /** Sous-collection privée : {@code users/{uid}/prive/contact} et
     *  {@code trajets/{id}/prive/contact} (décision D7). */
    public static final String PRIVE = "prive";
    public static final String DOC_CONTACT = "contact";

    // Noms de champs utilisés dans les requêtes et les tris. Seuls ceux dont on
    // se sert pour interroger Firestore sont listés : ailleurs, le mapping
    // automatique vers les modèles suffit.
    public static final String CHAMP_CONDUCTEUR_ID = "conducteurId";
    public static final String CHAMP_VILLE_DEPART = "villeDepart";
    public static final String CHAMP_VILLE_ARRIVEE = "villeArrivee";
    public static final String CHAMP_DATE_HEURE = "dateHeure";
    public static final String CHAMP_PLACES_RESTANTES = "placesRestantes";
    public static final String CHAMP_STATUT = "statut";
    public static final String CHAMP_PASSAGER_ID = "passagerId";
    public static final String CHAMP_TRAJET_ID = "trajetId";
    public static final String CHAMP_DATE_RESERVATION = "dateReservation";

    private CheminsFirestore() {
        // Classe utilitaire : jamais instanciée.
    }
}
