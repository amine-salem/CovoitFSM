package tn.fsm.covoitfsm.data.model;

/**
 * Le contact privé d'un étudiant — document
 * {@code users/{uid}/prive/contact}.
 *
 * <p>Une classe entière pour un seul champ peut sembler excessif. Elle est
 * justifiée par la sécurité, pas par la structure : ce champ vit dans un
 * document séparé parce que les règles Firestore autorisent la lecture
 * document par document et jamais champ par champ (décision D7). Lui donner
 * son propre modèle rend cette frontière visible dans le code — on ne peut pas
 * lire un téléphone en croyant lire un profil.
 */
public class Contact {

    private String telephone;

    public Contact() {
        // Requis par Firestore.
    }

    public Contact(String telephone) {
        this.telephone = telephone;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }
}
