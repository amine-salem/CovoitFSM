package tn.fsm.covoitfsm.data.repository;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

import tn.fsm.covoitfsm.data.firestore.CheminsFirestore;

/**
 * Accès aux profils étudiants dans Cloud Firestore.
 *
 * <p>Un profil vit dans DEUX documents, pour une raison de sécurité et non de
 * confort (décision D7) :
 * <ul>
 *   <li>{@code users/{uid}} — nom, ville, date d'inscription. Lisible par tout
 *       étudiant connecté, parce qu'il faut afficher le nom du conducteur.</li>
 *   <li>{@code users/{uid}/prive/contact} — le téléphone, lisible par son seul
 *       propriétaire.</li>
 * </ul>
 * Les règles Firestore autorisent la lecture document par document, jamais
 * champ par champ : un téléphone rangé à côté du nom serait lisible par
 * quiconque peut lire le nom.
 */
public class UtilisateurRepository {

    private final FirebaseFirestore db;

    public UtilisateurRepository() {
        this(FirebaseFirestore.getInstance());
    }

    UtilisateurRepository(FirebaseFirestore db) {
        this.db = db;
    }

    /**
     * Crée le profil public et le contact privé en une seule écriture atomique.
     *
     * <p>Un {@link WriteBatch} garantit que les deux documents sont écrits
     * ensemble, ou aucun. Sans lui, le profil pourrait exister sans téléphone,
     * ou l'inverse — et rien dans l'application ne rattraperait cet état.
     *
     * <p>À ne pas confondre avec une transaction : un batch écrit
     * atomiquement mais ne LIT rien et ne vérifie aucune version. C'est
     * suffisant ici, puisqu'on ne décide rien à partir de l'état courant. La
     * réservation, elle, devra lire avant d'écrire : ce sera une vraie
     * transaction (Milestone 7).
     *
     * <p>{@code dateInscription} utilise {@link FieldValue#serverTimestamp()} :
     * l'heure est fixée par le serveur. L'horloge d'un téléphone peut être
     * fausse, voire modifiée exprès, et une date d'inscription dans le futur
     * fausserait n'importe quel tri.
     */
    public Task<Void> creerProfil(@NonNull String uid,
                                  @NonNull String nom,
                                  @NonNull String ville,
                                  @NonNull String telephone) {

        DocumentReference refProfil = db.collection(CheminsFirestore.USERS).document(uid);
        DocumentReference refContact = refProfil
                .collection(CheminsFirestore.PRIVE)
                .document(CheminsFirestore.DOC_CONTACT);

        Map<String, Object> profil = new HashMap<>();
        profil.put("nom", nom.trim());
        profil.put("ville", ville);
        profil.put("dateInscription", FieldValue.serverTimestamp());

        Map<String, Object> contact = new HashMap<>();
        contact.put("telephone", telephone.trim());

        WriteBatch lot = db.batch();
        lot.set(refProfil, profil);
        lot.set(refContact, contact);
        return lot.commit();
    }

    /** Lecture ponctuelle du profil public, utilisée après connexion. */
    public Task<com.google.firebase.firestore.DocumentSnapshot> lireProfil(@NonNull String uid) {
        return db.collection(CheminsFirestore.USERS).document(uid).get();
    }
}
