package tn.fsm.covoitfsm.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * Accès à Firebase Authentication.
 *
 * <p>Firebase Auth gère l'identité : le couple email / mot de passe, et l'uid
 * stable qui en découle. Il ne stocke PAS le profil (nom, ville, téléphone) :
 * c'est le rôle de {@link UtilisateurRepository}. Cette séparation n'est pas un
 * choix d'architecture, c'est la réalité de Firebase — ce sont deux services
 * distincts, et c'est la raison pour laquelle une inscription est forcément en
 * deux temps.
 *
 * <p>Le mot de passe ne transite jamais par le reste de l'application : il
 * entre ici et part directement au SDK. Il n'est ni journalisé, ni stocké, ni
 * conservé dans un ViewModel.
 */
public class AuthRepository {

    private final FirebaseAuth auth;

    public AuthRepository() {
        this(FirebaseAuth.getInstance());
    }

    /** Constructeur visible pour les tests, qui peuvent injecter un faux. */
    AuthRepository(FirebaseAuth auth) {
        this.auth = auth;
    }

    /**
     * L'utilisateur actuellement connecté, ou {@code null}.
     *
     * <p>Le SDK conserve la session sur l'appareil : un étudiant qui a fermé
     * l'application la retrouve connectée. C'est pour cela que
     * {@code MainActivity} peut décider de l'écran d'accueil sans aucun appel
     * réseau.
     */
    @Nullable
    public FirebaseUser utilisateurCourant() {
        return auth.getCurrentUser();
    }

    public boolean estConnecte() {
        return auth.getCurrentUser() != null;
    }

    @Nullable
    public String uidCourant() {
        FirebaseUser utilisateur = auth.getCurrentUser();
        return utilisateur == null ? null : utilisateur.getUid();
    }

    public Task<AuthResult> inscrire(@NonNull String email, @NonNull String motDePasse) {
        return auth.createUserWithEmailAndPassword(email.trim(), motDePasse);
    }

    public Task<AuthResult> connecter(@NonNull String email, @NonNull String motDePasse) {
        return auth.signInWithEmailAndPassword(email.trim(), motDePasse);
    }

    /**
     * Déconnexion. Purement locale et immédiate : elle efface la session de
     * l'appareil, sans aller-retour réseau, donc elle fonctionne hors ligne.
     */
    public void deconnecter() {
        auth.signOut();
    }

    /**
     * Supprime le compte qui vient d'être créé.
     *
     * <p>Sert uniquement à annuler une inscription dont la seconde étape (le
     * profil Firestore) a échoué — voir {@code AuthViewModel}. Sans cela, un
     * compte existerait sans profil : l'étudiant pourrait se connecter mais
     * n'apparaîtrait nulle part.
     */
    public Task<Void> supprimerCompteCourant() {
        FirebaseUser utilisateur = auth.getCurrentUser();
        if (utilisateur == null) {
            return Tasks.forResult(null);
        }
        return utilisateur.delete();
    }
}
