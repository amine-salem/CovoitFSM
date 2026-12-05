package tn.fsm.covoitfsm.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.Map;

import tn.fsm.covoitfsm.data.firestore.CheminsFirestore;
import tn.fsm.covoitfsm.data.firestore.DocumentLiveData;
import tn.fsm.covoitfsm.data.firestore.Reponse;
import tn.fsm.covoitfsm.data.model.Contact;
import tn.fsm.covoitfsm.data.model.Utilisateur;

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

    /**
     * Le profil public, observé en TEMPS RÉEL.
     *
     * <p>Une lecture ponctuelle ({@code get()}) suffirait à afficher l'écran,
     * mais une écoute le garde juste sans effort : si le profil change ailleurs
     * — deuxième appareil, console Firebase, correction par un administrateur —
     * l'écran se met à jour sans qu'on ait écrit la moindre ligne de
     * rafraîchissement. C'est aussi le mécanisme dont dépendra l'affichage des
     * places restantes (F6), donc autant le mettre en place ici, sur un cas
     * simple.
     */
    public LiveData<Reponse<Utilisateur>> observerProfil(@NonNull String uid) {
        return new DocumentLiveData<>(
                db.collection(CheminsFirestore.USERS).document(uid),
                Utilisateur.class);
    }

    /** Le contact privé, observé de la même façon. */
    public LiveData<Reponse<Contact>> observerContact(@NonNull String uid) {
        return new DocumentLiveData<>(
                db.collection(CheminsFirestore.USERS).document(uid)
                        .collection(CheminsFirestore.PRIVE)
                        .document(CheminsFirestore.DOC_CONTACT),
                Contact.class);
    }

    /**
     * Met à jour le profil et le téléphone, atomiquement.
     *
     * <p>On utilise {@code update()} et non {@code set()} : {@code set()}
     * remplacerait le document entier et effacerait {@code dateInscription},
     * ce que la règle de sécurité refuse justement
     * ({@code request.resource.data.dateInscription == resource.data.dateInscription}).
     * {@code update()} ne touche que les champs nommés, donc le document
     * résultant conserve sa date et la règle passe.
     */
    public Task<Void> modifierProfil(@NonNull String uid,
                                     @NonNull String nom,
                                     @NonNull String ville,
                                     @NonNull String telephone) {

        DocumentReference refProfil = db.collection(CheminsFirestore.USERS).document(uid);
        DocumentReference refContact = refProfil
                .collection(CheminsFirestore.PRIVE)
                .document(CheminsFirestore.DOC_CONTACT);

        WriteBatch lot = db.batch();
        lot.update(refProfil, "nom", nom.trim(), "ville", ville);
        // set() et non update() : le document de contact peut ne pas exister
        // si le profil a été créé par une version antérieure de l'application.
        lot.set(refContact, new Contact(telephone.trim()));
        return lot.commit();
    }
}
