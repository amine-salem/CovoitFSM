package tn.fsm.covoitfsm.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import tn.fsm.covoitfsm.data.firestore.CheminsFirestore;
import tn.fsm.covoitfsm.data.firestore.DocumentLiveData;
import tn.fsm.covoitfsm.data.firestore.QueryLiveData;
import tn.fsm.covoitfsm.data.firestore.Reponse;
import tn.fsm.covoitfsm.data.model.Reservation;
import tn.fsm.covoitfsm.data.model.Trajet;

/**
 * Réservation et annulation d'une place (F6, F7).
 *
 * <p>C'est la pièce la plus délicate du projet. Tout y passe par une
 * <b>transaction Firestore</b>, jamais par deux écritures successives.
 */
public class ReservationRepository {

    /**
     * Chaque refus métier a son type, pour que le ViewModel choisisse le bon
     * message français sans analyser une chaîne d'erreur.
     *
     * <p>Ce sont des exceptions <b>non contrôlées</b>, et pas par paresse : le
     * bloc d'une transaction Firestore ne déclare que
     * {@code FirebaseFirestoreException}, donc il ne peut pas propager
     * d'exception contrôlée. Les faire hériter de {@link RuntimeException} est
     * la seule façon de les laisser remonter jusqu'au {@code Task} en échec.
     */
    public static class RefusReservation extends RuntimeException {}

    public static class TrajetIntrouvableException extends RefusReservation {}
    public static class TrajetNonReservableException extends RefusReservation {}
    public static class PlusDePlaceException extends RefusReservation {}
    public static class PropreTrajetException extends RefusReservation {}
    public static class DejaReserveException extends RefusReservation {}
    public static class ReservationIntrouvableException extends RefusReservation {}
    public static class TelephoneManquantException extends RefusReservation {}

    private final FirebaseFirestore db;

    public ReservationRepository() {
        this(FirebaseFirestore.getInstance());
    }

    ReservationRepository(FirebaseFirestore db) {
        this.db = db;
    }

    /** La réservation de cet utilisateur sur ce trajet, observée en direct. */
    public LiveData<Reponse<Reservation>> observerMaReservation(@NonNull String trajetId,
                                                                @NonNull String passagerId) {
        return new DocumentLiveData<>(
                db.collection(CheminsFirestore.RESERVATIONS)
                        .document(Reservation.construireId(trajetId, passagerId)),
                Reservation.class);
    }

    /**
     * Les réservations d'un passager (F8), de la plus récente à la plus
     * ancienne.
     *
     * <p>Le filtre sur {@code passagerId} est ce qui rend la requête
     * <b>permise</b>, et pas seulement pertinente : voir
     * {@link #observerPassagers}.
     */
    public LiveData<Reponse<List<Reservation>>> observerMesReservations(
            @NonNull String passagerId) {
        return new QueryLiveData<>(
                db.collection(CheminsFirestore.RESERVATIONS)
                        .whereEqualTo(CheminsFirestore.CHAMP_PASSAGER_ID, passagerId)
                        .orderBy(CheminsFirestore.CHAMP_DATE_RESERVATION,
                                Query.Direction.DESCENDING),
                Reservation.class);
    }

    /**
     * Les passagers confirmés d'un trajet, pour son conducteur (F8).
     *
     * <p><b>Le filtre {@code conducteurId} n'est pas décoratif : sans lui, les
     * règles refusent la requête.</b> C'est le principe « les règles ne sont
     * pas des filtres ». Sur la lecture d'un seul document, la règle voit le
     * document réel. Sur une <b>requête</b>, Firestore ne lit pas les documents
     * pour décider : il évalue la règle contre les <b>contraintes de la
     * requête</b>. {@code resource.data} ne contient donc que les champs
     * filtrés, et tout autre champ y est absent — le lire ne renvoie pas
     * {@code false}, cela lève une erreur d'évaluation qui refuse la requête
     * entière.
     *
     * <p>Autrement dit : une requête doit filtrer sur le champ qui l'autorise.
     * Le défaut a été trouvé sur l'émulateur local, qui a nommé la cause
     * (« Property passagerId is undefined on object. for 'list' ») là où la
     * production n'aurait dit que « Missing or insufficient permissions ».
     *
     * <p>Ce filtre n'affaiblit rien : un étudiant qui interroge avec
     * {@code conducteurId == son propre uid} obtient bien une réponse
     * autorisée, mais vide, puisqu'aucune réservation ne le désigne comme
     * conducteur.
     */
    public LiveData<Reponse<List<Reservation>>> observerPassagers(@NonNull String trajetId,
                                                                  @NonNull String conducteurId) {
        return new QueryLiveData<>(
                db.collection(CheminsFirestore.RESERVATIONS)
                        .whereEqualTo(CheminsFirestore.CHAMP_CONDUCTEUR_ID, conducteurId)
                        .whereEqualTo(CheminsFirestore.CHAMP_TRAJET_ID, trajetId)
                        .whereEqualTo(CheminsFirestore.CHAMP_STATUT,
                                Reservation.STATUT_CONFIRMEE),
                Reservation.class);
    }

    /**
     * Réserve une place (F6).
     *
     * <p><b>Pourquoi une transaction et pas deux écritures.</b> Il faut lire
     * {@code placesRestantes}, décider s'il en reste, puis écrire. Entre la
     * lecture et l'écriture, un autre passager peut réserver la même place.
     * Avec deux opérations séparées, les deux lisent « 1 », les deux écrivent
     * « 0 », et deux passagers obtiennent la même place <b>sans la moindre
     * erreur</b> — un bug invisible en test mono-utilisateur et garanti le
     * jour de la démonstration.
     *
     * <p>Une transaction Firestore utilise un contrôle de concurrence
     * optimiste : elle retient la version de chaque document lu et ne valide
     * que si rien n'a changé. Sinon elle <b>ré-exécute tout le bloc</b> sur des
     * données fraîches, et notre propre contrôle rejette alors proprement la
     * seconde tentative.
     *
     * <p>Règle de Firestore à respecter : <b>toutes les lectures avant toute
     * écriture</b>. Le téléphone du passager est donc lu AVANT la transaction,
     * et non dedans.
     */
    public Task<Void> reserver(@NonNull String trajetId, @NonNull String passagerId) {

        DocumentReference refContact = db.collection(CheminsFirestore.USERS)
                .document(passagerId)
                .collection(CheminsFirestore.PRIVE)
                .document(CheminsFirestore.DOC_CONTACT);

        return refContact.get().continueWithTask(lecture -> {
            String telephone = lecture.isSuccessful() && lecture.getResult() != null
                    ? lecture.getResult().getString("telephone") : null;
            if (telephone == null || telephone.trim().isEmpty()) {
                // Sans numéro, le conducteur ne pourrait pas joindre son
                // passager : F10 serait cassé en silence.
                throw new TelephoneManquantException();
            }
            return executerReservation(trajetId, passagerId, telephone.trim());
        });
    }

    private Task<Void> executerReservation(String trajetId, String passagerId, String telephone) {

        DocumentReference refTrajet =
                db.collection(CheminsFirestore.TRAJETS).document(trajetId);
        DocumentReference refReservation = db.collection(CheminsFirestore.RESERVATIONS)
                .document(Reservation.construireId(trajetId, passagerId));

        return db.runTransaction(transaction -> {
            // ---- LECTURES (toutes, avant la moindre écriture) ----
            DocumentSnapshot trajetSnap = transaction.get(refTrajet);
            DocumentSnapshot resaSnap = transaction.get(refReservation);

            if (!trajetSnap.exists()) {
                throw new TrajetIntrouvableException();
            }
            Trajet trajet = trajetSnap.toObject(Trajet.class);
            if (trajet == null) {
                throw new TrajetIntrouvableException();
            }
            if (!trajet.estActif() || trajet.estTermine(new Date())) {
                throw new TrajetNonReservableException();
            }
            if (passagerId.equals(trajet.getConducteurId())) {
                throw new PropreTrajetException();
            }
            if (resaSnap.exists()) {
                Reservation existante = resaSnap.toObject(Reservation.class);
                if (existante != null && existante.estConfirmee()) {
                    throw new DejaReserveException();
                }
            }
            // Le contrôle décisif. Il est DANS la transaction, donc il porte
            // sur une valeur dont la version sera vérifiée au commit.
            if (trajet.getPlacesRestantes() <= 0) {
                throw new PlusDePlaceException();
            }

            // ---- ÉCRITURES ----
            Map<String, Object> reservation = new HashMap<>();
            reservation.put("trajetId", trajetId);
            reservation.put("passagerId", passagerId);
            // Recopié du trajet, qui vient d'être lu dans cette même
            // transaction : la valeur est donc forcément cohérente avec lui.
            // La règle de création le vérifie de son côté.
            reservation.put("conducteurId", trajet.getConducteurId());
            reservation.put("statut", Reservation.STATUT_CONFIRMEE);
            reservation.put("dateReservation", Timestamp.now());
            reservation.put("telephonePassager", telephone);
            transaction.set(refReservation, reservation);

            transaction.update(refTrajet, CheminsFirestore.CHAMP_PLACES_RESTANTES,
                    trajet.getPlacesRestantes() - 1);
            return null;
        });
    }

    /**
     * Annule une réservation et rend la place (F7).
     *
     * <p>Image en miroir de la réservation, et pour la même raison : rendre la
     * place suppose de lire le compteur, donc de le relire au commit. Le
     * plafond à {@code placesTotal} protège contre une double annulation qui
     * ferait apparaître plus de places que le véhicule n'en a.
     */
    public Task<Void> annuler(@NonNull String trajetId, @NonNull String passagerId) {

        DocumentReference refTrajet =
                db.collection(CheminsFirestore.TRAJETS).document(trajetId);
        DocumentReference refReservation = db.collection(CheminsFirestore.RESERVATIONS)
                .document(Reservation.construireId(trajetId, passagerId));

        return db.runTransaction(transaction -> {
            DocumentSnapshot resaSnap = transaction.get(refReservation);
            DocumentSnapshot trajetSnap = transaction.get(refTrajet);

            if (!resaSnap.exists()) {
                throw new ReservationIntrouvableException();
            }
            Reservation reservation = resaSnap.toObject(Reservation.class);
            if (reservation == null || !reservation.estConfirmee()) {
                throw new ReservationIntrouvableException();
            }
            if (!trajetSnap.exists()) {
                throw new TrajetIntrouvableException();
            }
            Trajet trajet = trajetSnap.toObject(Trajet.class);
            if (trajet == null) {
                throw new TrajetIntrouvableException();
            }

            transaction.update(refReservation, CheminsFirestore.CHAMP_STATUT,
                    Reservation.STATUT_ANNULEE);

            int rendues = Math.min(trajet.getPlacesRestantes() + 1, trajet.getPlacesTotal());
            transaction.update(refTrajet, CheminsFirestore.CHAMP_PLACES_RESTANTES, rendues);
            return null;
        });
    }
}
