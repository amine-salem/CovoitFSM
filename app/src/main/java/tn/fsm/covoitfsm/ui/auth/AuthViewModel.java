package tn.fsm.covoitfsm.ui.auth;

import android.util.Log;

import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestoreException;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.data.repository.AuthRepository;
import tn.fsm.covoitfsm.data.repository.UtilisateurRepository;
import tn.fsm.covoitfsm.ui.common.Resource;
import tn.fsm.covoitfsm.util.Validation;

/**
 * État des écrans de connexion et d'inscription.
 *
 * <p>Pourquoi un {@code ViewModel} et pas simplement du code dans l'Activity :
 * une rotation d'écran détruit et recrée l'Activity. Une inscription lancée
 * depuis {@code onCreate} repartirait de zéro, et le callback reviendrait vers
 * une Activity morte. Le ViewModel, lui, survit à la rotation ; le résultat
 * attend que le nouvel écran vienne l'observer.
 *
 * <p>Cette classe ne détient aucun {@code Context} et aucune {@code View}.
 * Elle décide QUELLE erreur afficher, sous forme d'identifiant
 * {@code R.string.…} ; c'est l'Activity qui traduit en texte.
 *
 * <p>Le succès est publié sous forme d'<b>uid</b> et non de
 * {@code FirebaseUser}. C'est volontaire : si l'état exposait un type Firebase,
 * chaque Activity devrait l'importer, et la couche UI cesserait d'ignorer
 * Firebase — exactement ce que l'architecture interdit. Traduire le type est le
 * travail du ViewModel.
 */
public class AuthViewModel extends ViewModel {

    private static final String TAG = "CovoitFSM";

    private final AuthRepository authRepository;
    private final UtilisateurRepository utilisateurRepository;

    /** Contient l'uid en cas de succès. */
    private final MutableLiveData<Resource<String>> etat = new MutableLiveData<>();

    public AuthViewModel() {
        this(new AuthRepository(), new UtilisateurRepository());
    }

    AuthViewModel(AuthRepository authRepository, UtilisateurRepository utilisateurRepository) {
        this.authRepository = authRepository;
        this.utilisateurRepository = utilisateurRepository;
    }

    public LiveData<Resource<String>> getEtat() {
        return etat;
    }

    // ------------------------------------------------------------- session

    /**
     * Y a-t-il une session active ? Réponse locale et immédiate : le SDK
     * conserve la session sur l'appareil, donc aucun appel réseau n'est
     * nécessaire et l'écran d'accueil ne clignote pas au démarrage.
     */
    public boolean estConnecte() {
        return authRepository.estConnecte();
    }

    public String emailCourant() {
        FirebaseUser utilisateur = authRepository.utilisateurCourant();
        return utilisateur == null ? "" : String.valueOf(utilisateur.getEmail());
    }

    public void deconnecter() {
        authRepository.deconnecter();
    }

    // ---------------------------------------------------------------- connexion

    public void connecter(String email, String motDePasse) {
        if (!Validation.emailValide(email)) {
            etat.setValue(Resource.erreur(R.string.erreur_email_invalide));
            return;
        }
        if (!Validation.champRempli(motDePasse)) {
            etat.setValue(Resource.erreur(R.string.erreur_champ_obligatoire));
            return;
        }

        etat.setValue(Resource.chargement());
        authRepository.connecter(email, motDePasse)
                .addOnSuccessListener(resultat -> {
                    FirebaseUser utilisateur = resultat.getUser();
                    if (utilisateur == null) {
                        etat.setValue(Resource.erreur(R.string.erreur_inconnue));
                    } else {
                        etat.setValue(Resource.succes(utilisateur.getUid()));
                    }
                })
                .addOnFailureListener(erreur -> etat.setValue(traduire(erreur)));
    }

    // -------------------------------------------------------------- inscription

    /**
     * Inscription en deux étapes, car Firebase Auth et Firestore sont deux
     * services distincts : il n'existe aucune transaction qui les couvre tous
     * les deux.
     *
     * <ol>
     *   <li>Créer le compte (email + mot de passe).</li>
     *   <li>Écrire le profil et le contact privé, atomiquement.</li>
     * </ol>
     *
     * <p>Si l'étape 2 échoue, on SUPPRIME le compte créé à l'étape 1. Sans ce
     * rattrapage, l'étudiant aurait un compte utilisable mais aucun profil :
     * connecté, et pourtant invisible partout dans l'application. Pire, une
     * seconde tentative échouerait avec « email déjà utilisé », le laissant
     * définitivement coincé.
     *
     * <p>Limite assumée : si la suppression échoue à son tour (réseau coupé au
     * mauvais moment), le compte orphelin subsiste. C'est bien moins probable,
     * et le Milestone 4 détectera un profil manquant à la connexion.
     */
    public void inscrire(String nom,
                         String email,
                         String telephone,
                         String ville,
                         String motDePasse) {

        @StringRes int erreurSaisie = validerInscription(nom, email, telephone, ville, motDePasse);
        if (erreurSaisie != 0) {
            etat.setValue(Resource.erreur(erreurSaisie));
            return;
        }

        etat.setValue(Resource.chargement());

        authRepository.inscrire(email, motDePasse)
                .addOnSuccessListener(resultat -> {
                    FirebaseUser utilisateur = resultat.getUser();
                    if (utilisateur == null) {
                        etat.setValue(Resource.erreur(R.string.erreur_inconnue));
                        return;
                    }
                    creerProfilPuisTerminer(utilisateur.getUid(), nom, ville, telephone);
                })
                .addOnFailureListener(erreur -> etat.setValue(traduire(erreur)));
    }

    private void creerProfilPuisTerminer(String uid,
                                         String nom,
                                         String ville,
                                         String telephone) {

        utilisateurRepository.creerProfil(uid, nom, ville, telephone)
                .addOnSuccessListener(ignore -> etat.setValue(Resource.succes(uid)))
                .addOnFailureListener(erreurProfil -> {
                    Log.w(TAG, "Profil non cree, annulation du compte", erreurProfil);
                    authRepository.supprimerCompteCourant()
                            .addOnCompleteListener(ignore ->
                                    etat.setValue(Resource.erreur(
                                            R.string.erreur_inscription_profil,
                                            erreurProfil.getMessage())));
                });
    }

    @StringRes
    private int validerInscription(String nom,
                                   String email,
                                   String telephone,
                                   String ville,
                                   String motDePasse) {
        if (!Validation.champRempli(nom)) {
            return R.string.erreur_nom_obligatoire;
        }
        if (!Validation.emailValide(email)) {
            return R.string.erreur_email_invalide;
        }
        if (!Validation.telephoneValide(telephone)) {
            return R.string.erreur_telephone_invalide;
        }
        if (!Validation.champRempli(ville)) {
            return R.string.erreur_ville_obligatoire;
        }
        if (!Validation.motDePasseValide(motDePasse)) {
            return R.string.erreur_mot_de_passe_court;
        }
        return 0;
    }

    // ----------------------------------------------------------- traduction

    /**
     * Traduit une exception Firebase en message français.
     *
     * <p>Les messages du SDK sont en anglais et parlent d'implémentation
     * (« The password is invalid or the user does not have a password »). Les
     * afficher tels quels serait illisible, et contraire à l'exigence
     * d'interface en français.
     */
    private Resource<String> traduire(Exception erreur) {
        Log.w(TAG, "Echec authentification", erreur);
        return Resource.erreur(codeMessage(erreur), erreur.getMessage());
    }

    @StringRes
    private int codeMessage(Exception erreur) {
        if (erreur instanceof FirebaseAuthWeakPasswordException) {
            return R.string.erreur_mot_de_passe_court;
        }
        if (erreur instanceof FirebaseAuthUserCollisionException) {
            return R.string.erreur_email_deja_utilise;
        }
        // Firebase renvoie aussi cette exception pour un email inconnu, afin de
        // ne pas révéler quels comptes existent. Le message français est donc
        // volontairement ambigu : « email ou mot de passe incorrect ».
        if (erreur instanceof FirebaseAuthInvalidCredentialsException
                || erreur instanceof FirebaseAuthInvalidUserException) {
            return R.string.erreur_identifiants_invalides;
        }
        if (erreur instanceof FirebaseNetworkException) {
            return R.string.erreur_reseau;
        }
        if (erreur instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) erreur).getCode()
                == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            return R.string.erreur_permission;
        }
        return R.string.erreur_inconnue;
    }
}
