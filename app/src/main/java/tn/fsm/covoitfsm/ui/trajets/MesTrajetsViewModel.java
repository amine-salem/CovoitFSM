package tn.fsm.covoitfsm.ui.trajets;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.util.List;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.data.firestore.Reponse;
import tn.fsm.covoitfsm.data.model.Trajet;
import tn.fsm.covoitfsm.data.repository.AuthRepository;
import tn.fsm.covoitfsm.data.repository.TrajetRepository;
import tn.fsm.covoitfsm.ui.common.Resource;
import tn.fsm.covoitfsm.ui.common.TraducteurErreur;

/**
 * État de l'écran « Mes trajets » (F8) : les trajets publiés par
 * l'utilisateur connecté, du plus récent au plus ancien.
 *
 * <p>Aucun filtre de statut ni de date, contrairement à la recherche : c'est
 * un historique de conducteur, donc les trajets annulés et passés doivent y
 * figurer.
 */
public class MesTrajetsViewModel extends ViewModel {

    private final LiveData<Resource<List<Trajet>>> trajets;

    public MesTrajetsViewModel() {
        this(new AuthRepository(), new TrajetRepository());
    }

    MesTrajetsViewModel(AuthRepository authRepository, TrajetRepository trajetRepository) {
        String uid = authRepository.uidCourant();

        if (uid == null) {
            // Cas réel, pas défensif pour la forme : le jeton peut expirer
            // pendant que l'écran est ouvert. Une requête lancée sans uid
            // reviendrait en « permission refusée », message qui n'apprendrait
            // rien à l'utilisateur.
            MutableLiveData<Resource<List<Trajet>>> session = new MutableLiveData<>();
            session.setValue(Resource.erreur(R.string.erreur_session_expiree));
            trajets = session;
        } else {
            trajets = Transformations.map(
                    trajetRepository.observerMesTrajets(uid), this::convertir);
        }
    }

    public LiveData<Resource<List<Trajet>>> getTrajets() {
        return trajets;
    }

    /** Une liste vide reste un SUCCÈS : l'écran dira « aucun trajet publié ». */
    private Resource<List<Trajet>> convertir(Reponse<List<Trajet>> reponse) {
        if (reponse.estErreur()) {
            return Resource.erreur(TraducteurErreur.messagePour(reponse.getErreur()),
                    reponse.getErreur() == null ? null : reponse.getErreur().getMessage());
        }
        return Resource.succes(reponse.getDonnees());
    }
}
