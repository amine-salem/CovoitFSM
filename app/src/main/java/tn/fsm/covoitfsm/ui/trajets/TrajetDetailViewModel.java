package tn.fsm.covoitfsm.ui.trajets;

import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.data.firestore.Reponse;
import tn.fsm.covoitfsm.data.model.Reservation;
import tn.fsm.covoitfsm.data.model.Trajet;
import tn.fsm.covoitfsm.data.model.Utilisateur;
import tn.fsm.covoitfsm.data.repository.AuthRepository;
import tn.fsm.covoitfsm.data.repository.ReservationRepository;
import tn.fsm.covoitfsm.data.repository.TrajetRepository;
import tn.fsm.covoitfsm.data.repository.UtilisateurRepository;
import tn.fsm.covoitfsm.ui.common.Resource;
import tn.fsm.covoitfsm.ui.common.TraducteurErreur;

/**
 * État du détail d'un trajet (F5), et des actions de réservation (F6, F7).
 *
 * <p>Le trajet est observé en temps réel : le nombre de places restantes
 * diminue sous les yeux de l'utilisateur quand quelqu'un d'autre réserve, sans
 * aucun rafraîchissement.
 */
public class TrajetDetailViewModel extends ViewModel {

    private static final String TAG = "CovoitFSM";

    private final AuthRepository authRepository;
    private final ReservationRepository reservationRepository;

    private final MutableLiveData<String> trajetId = new MutableLiveData<>();
    private final LiveData<Resource<Trajet>> trajet;
    private final LiveData<Resource<Utilisateur>> conducteur;
    private final LiveData<Reponse<Reservation>> maReservation;

    /** Résultat de la dernière action (réserver / annuler). */
    private final MutableLiveData<Resource<Boolean>> etatAction = new MutableLiveData<>();

    public TrajetDetailViewModel() {
        this(new AuthRepository(), new TrajetRepository(),
                new UtilisateurRepository(), new ReservationRepository());
    }

    TrajetDetailViewModel(AuthRepository authRepository,
                          TrajetRepository trajetRepository,
                          UtilisateurRepository utilisateurRepository,
                          ReservationRepository reservationRepository) {

        this.authRepository = authRepository;
        this.reservationRepository = reservationRepository;

        trajet = Transformations.switchMap(trajetId, id ->
                Transformations.map(trajetRepository.observerTrajet(id), this::convertir));

        // distinctUntilChanged évite de relancer un listener sur le profil du
        // conducteur à chaque décrément de placesRestantes : l'identifiant du
        // conducteur, lui, ne change jamais.
        LiveData<String> conducteurId = Transformations.distinctUntilChanged(
                Transformations.map(trajet, r ->
                        r.getDonnees() == null ? null : r.getDonnees().getConducteurId()));

        conducteur = Transformations.switchMap(conducteurId, uid -> uid == null
                ? new MutableLiveData<>(Resource.chargement())
                : Transformations.map(utilisateurRepository.observerProfil(uid), this::convertir));

        maReservation = Transformations.switchMap(trajetId, id -> {
            String uid = authRepository.uidCourant();
            if (uid == null) {
                return new MutableLiveData<>(Reponse.absent());
            }
            return reservationRepository.observerMaReservation(id, uid);
        });
    }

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

    public LiveData<Reponse<Reservation>> getMaReservation() {
        return maReservation;
    }

    public LiveData<Resource<Boolean>> getEtatAction() {
        return etatAction;
    }

    public boolean estMonTrajet(@Nullable Trajet t) {
        String uid = authRepository.uidCourant();
        return t != null && uid != null && uid.equals(t.getConducteurId());
    }

    // ------------------------------------------------------------ actions

    public void reserver() {
        String id = trajetId.getValue();
        String uid = authRepository.uidCourant();
        if (id == null || uid == null) {
            etatAction.setValue(Resource.erreur(R.string.erreur_session_expiree));
            return;
        }
        etatAction.setValue(Resource.chargement());
        reservationRepository.reserver(id, uid)
                .addOnSuccessListener(ignore -> etatAction.setValue(Resource.succes(true)))
                .addOnFailureListener(e -> etatAction.setValue(traduireAction(e)));
    }

    public void annuler() {
        String id = trajetId.getValue();
        String uid = authRepository.uidCourant();
        if (id == null || uid == null) {
            etatAction.setValue(Resource.erreur(R.string.erreur_session_expiree));
            return;
        }
        etatAction.setValue(Resource.chargement());
        reservationRepository.annuler(id, uid)
                .addOnSuccessListener(ignore -> etatAction.setValue(Resource.succes(false)))
                .addOnFailureListener(e -> etatAction.setValue(traduireAction(e)));
    }

    /**
     * Les refus métier ont chacun leur type d'exception, donc chacun son
     * message. Analyser le texte d'une erreur serait fragile ; le type, lui,
     * est vérifié par le compilateur.
     */
    private Resource<Boolean> traduireAction(Exception e) {
        Log.w(TAG, "Action de reservation en echec", e);
        return Resource.erreur(messagePour(e), e.getMessage());
    }

    @StringRes
    private int messagePour(Exception e) {
        Throwable cause = e instanceof RuntimeException && e.getCause() != null ? e.getCause() : e;
        if (cause instanceof ReservationRepository.PlusDePlaceException) {
            return R.string.erreur_plus_de_places;
        }
        if (cause instanceof ReservationRepository.DejaReserveException) {
            return R.string.erreur_deja_reserve;
        }
        if (cause instanceof ReservationRepository.PropreTrajetException) {
            return R.string.erreur_propre_trajet;
        }
        if (cause instanceof ReservationRepository.TrajetNonReservableException) {
            return R.string.erreur_trajet_termine;
        }
        if (cause instanceof ReservationRepository.TrajetIntrouvableException) {
            return R.string.erreur_trajet_introuvable;
        }
        if (cause instanceof ReservationRepository.ReservationIntrouvableException) {
            return R.string.erreur_reservation_introuvable;
        }
        if (cause instanceof ReservationRepository.TelephoneManquantException) {
            return R.string.erreur_telephone_profil;
        }
        return TraducteurErreur.messagePour(e);
    }

    private <T> Resource<T> convertir(Reponse<T> reponse) {
        if (reponse.estErreur()) {
            return Resource.erreur(TraducteurErreur.messagePour(reponse.getErreur()));
        }
        if (reponse.estAbsent()) {
            return Resource.erreur(R.string.erreur_trajet_introuvable);
        }
        return Resource.succes(reponse.getDonnees());
    }
}
