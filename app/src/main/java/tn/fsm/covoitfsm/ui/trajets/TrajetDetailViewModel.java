package tn.fsm.covoitfsm.ui.trajets;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import tn.fsm.covoitfsm.data.firestore.Reponse;
import tn.fsm.covoitfsm.data.model.Trajet;
import tn.fsm.covoitfsm.data.model.Utilisateur;
import tn.fsm.covoitfsm.data.repository.TrajetRepository;
import tn.fsm.covoitfsm.data.repository.UtilisateurRepository;
import tn.fsm.covoitfsm.ui.common.Resource;
import tn.fsm.covoitfsm.ui.common.TraducteurErreur;

/**
 * État du détail d'un trajet (F5).
 *
 * <p>Le trajet est observé en temps réel, et c'est ici que cela devient
 * visible : quand la réservation arrivera (Milestone 7), le nombre de places
 * restantes diminuera sous les yeux de l'utilisateur, sans rafraîchissement.
 */
public class TrajetDetailViewModel extends ViewModel {

    private final MutableLiveData<String> trajetId = new MutableLiveData<>();
    private final LiveData<Resource<Trajet>> trajet;
    private final LiveData<Resource<Utilisateur>> conducteur;

    public TrajetDetailViewModel() {
        this(new TrajetRepository(), new UtilisateurRepository());
    }

    TrajetDetailViewModel(TrajetRepository trajetRepository,
                          UtilisateurRepository utilisateurRepository) {

        trajet = Transformations.switchMap(trajetId, id ->
                Transformations.map(trajetRepository.observerTrajet(id),
                        r -> convertir(r, Trajet.class)));

        // On ne garde que l'identifiant du conducteur, et distinctUntilChanged
        // filtre les répétitions. Sans ce filtre, chaque mise à jour du trajet
        // — y compris une simple décrémentation de placesRestantes —
        // relancerait un nouveau listener sur le profil du conducteur, alors
        // que celui-ci n'a pas changé.
        LiveData<String> conducteurId = Transformations.distinctUntilChanged(
                Transformations.map(trajet, r ->
                        r.getDonnees() == null ? null : r.getDonnees().getConducteurId()));

        conducteur = Transformations.switchMap(conducteurId, uid -> {
            if (uid == null) {
                return new MutableLiveData<>(Resource.chargement());
            }
            return Transformations.map(utilisateurRepository.observerProfil(uid),
                    r -> convertir(r, Utilisateur.class));
        });
    }

    /** Appelé une seule fois par l'écran ; les appels suivants sont ignorés. */
    public void initialiser(String id) {
        if (trajetId.getValue() == null) {
            trajetId.setValue(id);
        }
    }

    public LiveData<Resource<Trajet>> getTrajet() {
        return trajet;
    }

    public LiveData<Resource<Utilisateur>> getConducteur() {
        return conducteur;
    }

    private <T> Resource<T> convertir(Reponse<T> reponse, Class<T> ignore) {
        if (reponse.estErreur()) {
            return Resource.erreur(TraducteurErreur.messagePour(reponse.getErreur()));
        }
        if (reponse.estAbsent()) {
            return Resource.erreur(tn.fsm.covoitfsm.R.string.erreur_trajet_introuvable);
        }
        return Resource.succes(reponse.getDonnees());
    }

    @Nullable
    public String idCourant() {
        return trajetId.getValue();
    }
}
