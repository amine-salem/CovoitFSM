package tn.fsm.covoitfsm.data.repository;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import tn.fsm.covoitfsm.data.firestore.CheminsFirestore;
import tn.fsm.covoitfsm.data.model.ContactTrajet;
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
