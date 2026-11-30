package tn.fsm.covoitfsm.data.model;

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
     * Il sera annoté {@code @DocumentId} au Milestone 2 ; sans cette
     * annotation, Firestore l'écrirait comme un champ ordinaire en double.
     */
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
