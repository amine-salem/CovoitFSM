package tn.fsm.covoitfsm.ui.profil;

import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.data.firestore.Reponse;
import tn.fsm.covoitfsm.data.model.Contact;
import tn.fsm.covoitfsm.data.model.Utilisateur;
import tn.fsm.covoitfsm.data.repository.AuthRepository;
import tn.fsm.covoitfsm.data.repository.UtilisateurRepository;
import tn.fsm.covoitfsm.ui.common.Resource;
import tn.fsm.covoitfsm.ui.common.TraducteurErreur;
import tn.fsm.covoitfsm.util.Validation;

/**
 * État de l'écran de profil (F2).
 *
 * <p>Le profil d'un étudiant vit dans DEUX documents — le profil public et le
 * contact privé (décision D7) — mais l'utilisateur n'a aucune raison de le
 * savoir. Ce ViewModel les réunit en un seul état d'écran.
 *
 * <p>C'est le rôle de {@link MediatorLiveData} : observer plusieurs sources et
 * publier une valeur dérivée. Les combiner dans l'Activity obligerait celle-ci
 * à gérer l'arrivée des deux documents dans un ordre quelconque, à savoir que
 * les données sont réparties en deux endroits, et à recommencer à chaque
 * rotation. Ici le recombinage est fait une fois, au bon niveau.
 *
 * <p>Le Mediator n'écoute ses sources que tant qu'il est lui-même observé,
 * donc les deux listeners Firestore restent liés au cycle de vie de l'écran.
 */
public class ProfilViewModel extends ViewModel {

    private static final String TAG = "CovoitFSM";

    private final AuthRepository authRepository;
    private final UtilisateurRepository utilisateurRepository;

    private final MediatorLiveData<Resource<ProfilAffiche>> etat = new MediatorLiveData<>();
    private final MutableLiveData<Resource<Boolean>> etatEnregistrement = new MutableLiveData<>();

    @Nullable private Utilisateur profil;
    @Nullable private Contact contact;
    private boolean profilRecu;
    private boolean contactRecu;

    public ProfilViewModel() {
        this(new AuthRepository(), new UtilisateurRepository());
    }

    ProfilViewModel(AuthRepository authRepository, UtilisateurRepository utilisateurRepository) {
        this.authRepository = authRepository;
        this.utilisateurRepository = utilisateurRepository;

        etat.setValue(Resource.chargement());

        String uid = authRepository.uidCourant();
        if (uid == null) {
            etat.setValue(Resource.erreur(R.string.erreur_session_expiree));
            return;
        }

        etat.addSource(utilisateurRepository.observerProfil(uid), reponse -> {
            profilRecu = true;
            profil = reponse.getDonnees();
            publier(reponse, null);
        });

        etat.addSource(utilisateurRepository.observerContact(uid), reponse -> {
            contactRecu = true;
            contact = reponse.getDonnees();
            publier(null, reponse);
        });
    }

    public LiveData<Resource<ProfilAffiche>> getEtat() {
        return etat;
    }

    public LiveData<Resource<Boolean>> getEtatEnregistrement() {
        return etatEnregistrement;
    }

    /**
     * Recombine les deux documents en un seul état affichable.
     *
     * <p>Une erreur sur le profil public est bloquante : sans lui, il n'y a
     * rien à montrer. Une erreur sur le contact privé ne l'est pas — on
     * affiche le profil avec un téléphone vide plutôt que de refuser l'écran
     * entier pour un champ.
     */
    private void publier(@Nullable Reponse<Utilisateur> reponseProfil,
                         @Nullable Reponse<Contact> reponseContact) {

        if (reponseProfil != null && reponseProfil.estErreur()) {
            etat.setValue(Resource.erreur(
                    TraducteurErreur.messagePour(reponseProfil.getErreur())));
            return;
        }

        // Compte sans profil : c'est le cas resté ouvert au Milestone 3, quand
        // l'inscription crée le compte mais que l'écriture du profil échoue ET
        // que la suppression de rattrapage échoue elle aussi. L'utilisateur est
        // connecté mais n'existe nulle part ; mieux vaut le dire que montrer un
        // écran vide.
        if (reponseProfil != null && reponseProfil.estAbsent()) {
            etat.setValue(Resource.erreur(R.string.erreur_profil_absent));
            return;
        }

        if (reponseContact != null && reponseContact.estErreur()) {
            Log.w(TAG, "Contact prive illisible", reponseContact.getErreur());
        }

        // On attend d'avoir entendu les DEUX sources avant de peindre, sinon
        // l'écran afficherait d'abord un téléphone vide puis le vrai, ce que
        // l'utilisateur verrait comme un clignotement.
        if (!profilRecu || !contactRecu || profil == null) {
            return;
        }

        etat.setValue(Resource.succes(new ProfilAffiche(
                profil.getNom(),
                profil.getVille(),
                contact == null || contact.getTelephone() == null ? "" : contact.getTelephone())));
    }

    /** Enregistre les modifications après validation côté client. */
    public void enregistrer(String nom, String ville, String telephone) {
        @StringRes int erreur = valider(nom, ville, telephone);
        if (erreur != 0) {
            etatEnregistrement.setValue(Resource.erreur(erreur));
            return;
        }

        String uid = authRepository.uidCourant();
        if (uid == null) {
            etatEnregistrement.setValue(Resource.erreur(R.string.erreur_session_expiree));
            return;
        }

        etatEnregistrement.setValue(Resource.chargement());
        utilisateurRepository.modifierProfil(uid, nom, ville, telephone)
                .addOnSuccessListener(ignore -> etatEnregistrement.setValue(Resource.succes(true)))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Enregistrement du profil en echec", e);
                    etatEnregistrement.setValue(
                            Resource.erreur(TraducteurErreur.messagePour(e), e.getMessage()));
                });
    }

    @StringRes
    private int valider(String nom, String ville, String telephone) {
        if (!Validation.nomValide(nom)) {
            return R.string.erreur_nom_longueur;
        }
        if (!Validation.champRempli(ville)) {
            return R.string.erreur_ville_obligatoire;
        }
        if (!Validation.telephoneValide(telephone)) {
            return R.string.erreur_telephone_invalide;
        }
        return 0;
    }

    /** Ce que l'écran affiche, indépendamment du découpage en deux documents. */
    public static final class ProfilAffiche {
        private final String nom;
        private final String ville;
        private final String telephone;

        ProfilAffiche(String nom, String ville, String telephone) {
            this.nom = nom == null ? "" : nom;
            this.ville = ville == null ? "" : ville;
            this.telephone = telephone;
        }

        public String getNom() {
            return nom;
        }

        public String getVille() {
            return ville;
        }

        public String getTelephone() {
            return telephone;
        }
    }
}
