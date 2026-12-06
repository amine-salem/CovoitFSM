package tn.fsm.covoitfsm.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

import tn.fsm.covoitfsm.data.firestore.CheminsFirestore;
import tn.fsm.covoitfsm.data.firestore.DocumentLiveData;
import tn.fsm.covoitfsm.data.firestore.QueryLiveData;
import tn.fsm.covoitfsm.data.firestore.Reponse;
import tn.fsm.covoitfsm.data.model.ContactTrajet;
import tn.fsm.covoitfsm.data.model.Reservation;
import tn.fsm.covoitfsm.data.model.Trajet;

/**
 * Accès aux trajets dans Cloud Firestore.
 */
public class TrajetRepository {

    /** Levée quand le conducteur n'a pas de numéro enregistré. */
    public static class TelephoneManquantException extends Exception {
        public TelephoneManquantException() {
            super("Aucun telephone dans le profil du conducteur");
        }
    }

    private final FirebaseFirestore db;

    public TrajetRepository() {
        this(FirebaseFirestore.getInstance());
    }

    TrajetRepository(FirebaseFirestore db) {
        this.db = db;
    }

    /**
     * Recherche de trajets (F4). Les trois filtres sont facultatifs.
     *
     * <p>Deux conditions sont toujours présentes, et ne viennent pas de
     * l'utilisateur :
     * <ul>
     *   <li>{@code statut == "actif"} — les trajets annulés disparaissent.</li>
     *   <li>{@code dateHeure > maintenant} — c'est la décision D11 rendue
     *       concrète. « Terminé » n'est jamais stocké, puisque sans serveur
     *       rien ne pourrait l'écrire au bon moment ; un trajet déjà parti est
     *       donc exclu par la requête elle-même.</li>
     * </ul>
     *
     * <p>Chaque combinaison de filtres est une forme de requête différente et
     * exige son propre index composite — ils sont déclarés dans
     * {@code firestore.indexes.json} et déployés avec le reste. Sans index, la
     * requête échoue : Firestore ne ralentit pas, il refuse.
     *
     * @param jour si non nul, limite aux trajets de cette journée
     */
    public LiveData<Reponse<List<Trajet>>> rechercher(@Nullable String villeDepart,
                                                      @Nullable String villeArrivee,
                                                      @Nullable Date jour) {

        Query requete = db.collection(CheminsFirestore.TRAJETS)
                .whereEqualTo(CheminsFirestore.CHAMP_STATUT, Trajet.STATUT_ACTIF);

        if (villeDepart != null) {
            requete = requete.whereEqualTo(CheminsFirestore.CHAMP_VILLE_DEPART, villeDepart);
        }
        if (villeArrivee != null) {
            requete = requete.whereEqualTo(CheminsFirestore.CHAMP_VILLE_ARRIVEE, villeArrivee);
        }

        Date maintenant = new Date();
        if (jour == null) {
            requete = requete.whereGreaterThan(CheminsFirestore.CHAMP_DATE_HEURE, maintenant);
        } else {
            Calendar debut = debutDeJournee(jour);
            Calendar fin = debutDeJournee(jour);
            fin.add(Calendar.DAY_OF_MONTH, 1);

            // Si la journée demandée est aujourd'hui, on part de maintenant :
            // afficher les trajets de ce matin déjà partis n'aiderait personne.
            Date borneBasse = debut.getTime().before(maintenant) ? maintenant : debut.getTime();

            requete = requete
                    .whereGreaterThan(CheminsFirestore.CHAMP_DATE_HEURE, borneBasse)
                    .whereLessThan(CheminsFirestore.CHAMP_DATE_HEURE, fin.getTime());
        }

        requete = requete.orderBy(CheminsFirestore.CHAMP_DATE_HEURE, Query.Direction.ASCENDING);

        return new QueryLiveData<>(requete, Trajet.class);
    }

    /**
     * Les trajets publiés par un conducteur (F8), du plus récent au plus
     * ancien.
     *
     * <p>Ni filtre de statut ni filtre de date, à l'inverse de
     * {@link #rechercher}. C'est voulu : un conducteur doit retrouver ses
     * trajets annulés et ses trajets passés — c'est son historique, pas une
     * recherche. L'index {@code conducteurId + dateHeure DESC} le couvre.
     */
    public LiveData<Reponse<List<Trajet>>> observerMesTrajets(@NonNull String conducteurId) {
        return new QueryLiveData<>(
                db.collection(CheminsFirestore.TRAJETS)
                        .whereEqualTo(CheminsFirestore.CHAMP_CONDUCTEUR_ID, conducteurId)
                        .orderBy(CheminsFirestore.CHAMP_DATE_HEURE, Query.Direction.DESCENDING),
                Trajet.class);
    }

    /**
     * Annule un trajet et, en cascade, toutes ses réservations confirmées
     * (F9).
     *
     * <p><b>Pourquoi un WriteBatch et pas une transaction.</b> Une transaction
     * Firestore ne sait lire que des documents <b>désignés par référence</b> ;
     * elle ne peut pas exécuter de requête. Or la liste des réservations à
     * annuler n'est connaissable que par une requête. Une transaction ne peut
     * donc pas exprimer cette opération du tout.
     *
     * <p>Un {@link WriteBatch} donne ce qui compte ici : l'atomicité des
     * <b>écritures</b>. Le lot passe en entier ou pas du tout, donc il est
     * impossible d'aboutir à un trajet annulé dont des passagers se croient
     * encore attendus.
     *
     * <p><b>Ce qu'il ne donne pas</b>, et il faut le dire : la requête n'est
     * pas dans le lot. Un passager qui réserve entre la requête et le commit
     * garde une réservation confirmée sur un trajet annulé. Sans serveur, cette
     * fenêtre ne peut pas être fermée — c'est la décision <b>D18</b>. Le
     * remède est de relancer l'annulation, qui est idempotente.
     *
     * <p>La taille du lot n'est pas un souci : les règles plafonnent
     * {@code placesTotal} à 6, donc au pire 7 écritures contre une limite de
     * 500.
     *
     * <p>Le filtre {@code conducteurId} n'est pas une précaution redondante :
     * sans lui, les règles refusent la requête. Voir
     * {@link ReservationRepository#observerPassagers}.
     */
    public Task<Void> annulerTrajet(@NonNull String trajetId, @NonNull String conducteurId) {

        DocumentReference refTrajet =
                db.collection(CheminsFirestore.TRAJETS).document(trajetId);

        Query confirmees = db.collection(CheminsFirestore.RESERVATIONS)
                .whereEqualTo(CheminsFirestore.CHAMP_CONDUCTEUR_ID, conducteurId)
                .whereEqualTo(CheminsFirestore.CHAMP_TRAJET_ID, trajetId)
                .whereEqualTo(CheminsFirestore.CHAMP_STATUT, Reservation.STATUT_CONFIRMEE);

        return confirmees.get().continueWithTask(lecture -> {
            if (!lecture.isSuccessful()) {
                return Tasks.forException(lecture.getException() == null
                        ? new IllegalStateException("Lecture des reservations en echec")
                        : lecture.getException());
            }

            WriteBatch lot = db.batch();
            lot.update(refTrajet, CheminsFirestore.CHAMP_STATUT, Trajet.STATUT_ANNULE);

            QuerySnapshot instantane = lecture.getResult();
            if (instantane != null) {
                for (DocumentSnapshot document : instantane.getDocuments()) {
                    // La règle de la réservation vérifie avec getAfter() que le
                    // trajet devient « annulé » DANS CE MÊME COMMIT. Retirer la
                    // ligne ci-dessus du lot ferait donc échouer toutes
                    // celles-ci, ce qui est exactement l'effet voulu.
                    lot.update(document.getReference(),
                            CheminsFirestore.CHAMP_STATUT, Reservation.STATUT_ANNULEE);
                }
            }
            return lot.commit();
        });
    }

    /** Un trajet précis, observé en temps réel (F5). */
    public LiveData<Reponse<Trajet>> observerTrajet(@NonNull String trajetId) {
        return new DocumentLiveData<>(
                db.collection(CheminsFirestore.TRAJETS).document(trajetId),
                Trajet.class);
    }

    /**
     * Le téléphone du conducteur attaché au trajet (F10) —
     * {@code trajets/{trajetId}/prive/contact}.
     *
     * <p>Ce document n'est lisible que par le conducteur et par un passager
     * ayant une réservation <b>confirmée</b> (décisions D7 et D21). Le
     * dépôt ne vérifie rien de tout cela : ce sont les règles qui décident, et
     * l'appelant reçoit un {@link Reponse#estErreur()} s'il n'y a pas droit.
     * C'est pourquoi l'appelant ne doit <b>pas</b> l'écouter « au cas où » :
     * voir {@code TrajetDetailViewModel}.
     */
    public LiveData<Reponse<ContactTrajet>> observerContactTrajet(@NonNull String trajetId) {
        return new DocumentLiveData<>(
                db.collection(CheminsFirestore.TRAJETS).document(trajetId)
                        .collection(CheminsFirestore.PRIVE)
                        .document(CheminsFirestore.DOC_CONTACT),
                ContactTrajet.class);
    }

    private static Calendar debutDeJournee(Date jour) {
        Calendar c = Calendar.getInstance();
        c.setTime(jour);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    /**
     * Publie un trajet (F3).
     *
     * <p>Deux documents sont écrits : le trajet lui-même, lisible par tout
     * étudiant connecté pour que la recherche fonctionne (F4), et son contact
     * privé, qui ne sera lisible que par le conducteur et par ses passagers
     * (F10, décision D7).
     *
     * <p>Le numéro n'est pas demandé à l'écran : il est lu depuis le profil du
     * conducteur. C'est ce qui rend la décision D7 réalisable — <b>chacun
     * copie son propre numéro</b>. Un passager ne pourrait pas écrire le numéro
     * du conducteur, puisqu'il n'a pas le droit de le lire ; le conducteur, lui,
     * lit le sien sans difficulté.
     *
     * <p>Les deux écritures passent par un {@link WriteBatch} : un trajet sans
     * contact serait injoignable, un contact sans trajet serait orphelin.
     */
    public Task<Void> publier(@NonNull String conducteurId, @NonNull Trajet trajet) {

        DocumentReference refContactProfil = db.collection(CheminsFirestore.USERS)
                .document(conducteurId)
                .collection(CheminsFirestore.PRIVE)
                .document(CheminsFirestore.DOC_CONTACT);

        return refContactProfil.get().continueWithTask(lecture -> {
            if (!lecture.isSuccessful()) {
                return Tasks.forException(lecture.getException() == null
                        ? new TelephoneManquantException()
                        : lecture.getException());
            }

            DocumentSnapshot instantane = lecture.getResult();
            String telephone = instantane == null ? null : instantane.getString("telephone");
            if (telephone == null || telephone.trim().isEmpty()) {
                // Mieux vaut refuser que publier un trajet que personne ne
                // pourra joindre : F10 serait cassé sans aucun message.
                return Tasks.forException(new TelephoneManquantException());
            }

            // document() sans argument fait générer l'identifiant par le SDK,
            // localement et sans aller-retour réseau.
            DocumentReference refTrajet = db.collection(CheminsFirestore.TRAJETS).document();

            WriteBatch lot = db.batch();
            lot.set(refTrajet, trajet);
            lot.set(refTrajet.collection(CheminsFirestore.PRIVE)
                            .document(CheminsFirestore.DOC_CONTACT),
                    new ContactTrajet(conducteurId, telephone.trim()));
            return lot.commit();
        });
    }
}
