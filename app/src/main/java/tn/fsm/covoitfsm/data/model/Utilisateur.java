package tn.fsm.covoitfsm.data.model;

import com.google.firebase.firestore.DocumentId;

import java.util.Date;

/**
 * Profil public d'un étudiant — document {@code users/{uid}}.
 *
 * <p>Le téléphone ne figure PAS ici : il vit dans le sous-document
 * {@code users/{uid}/prive/contact} (décision D7). Les règles de sécurité
 * Firestore autorisent la lecture document par document, pas champ par champ ;
 * un téléphone rangé à côté du nom serait donc lisible par tous dès que le nom
 * l'est.
 *
 * <p>Contraintes de sérialisation Firestore : constructeur public sans
 * argument, plus un getter et un setter par champ. Firestore instancie l'objet
 * vide puis appelle les setters.
 */
public class Utilisateur {

    /**
     * Identifiant du document, qui est aussi l'uid Firebase Authentication.
     *
     * <p>{@code @DocumentId} dit à Firestore d'alimenter ce champ depuis le
     * NOM du document à la lecture, et de ne jamais l'écrire comme champ. Sans
     * l'annotation, chaque document porterait son identifiant en double : une
     * fois comme nom, une fois comme donnée — et les deux pourraient diverger.
     */
    @DocumentId
    private String uid;

    private String nom;
    private String ville;
    private Date dateInscription;

    public Utilisateur() {
        // Requis par Firestore.
    }

    public Utilisateur(String uid, String nom, String ville, Date dateInscription) {
        this.uid = uid;
        this.nom = nom;
        this.ville = ville;
        this.dateInscription = dateInscription;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getVille() {
        return ville;
    }

    public void setVille(String ville) {
        this.ville = ville;
    }

    public Date getDateInscription() {
        return dateInscription;
    }

    public void setDateInscription(Date dateInscription) {
        this.dateInscription = dateInscription;
    }
}
