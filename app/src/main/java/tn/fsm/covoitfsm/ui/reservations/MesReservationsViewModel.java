package tn.fsm.covoitfsm.ui.reservations;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.data.firestore.Reponse;
import tn.fsm.covoitfsm.data.model.Reservation;
import tn.fsm.covoitfsm.data.model.Trajet;
import tn.fsm.covoitfsm.data.repository.AuthRepository;
import tn.fsm.covoitfsm.data.repository.ReservationRepository;
import tn.fsm.covoitfsm.data.repository.TrajetRepository;
import tn.fsm.covoitfsm.ui.common.Resource;
import tn.fsm.covoitfsm.ui.common.TraducteurErreur;

/**
 * État de l'écran « Mes réservations » (F8).
 *
 * <p><b>Le problème que cette classe résout.</b> Une réservation ne porte que
 * {@code trajetId} : ni villes, ni heure de départ. Une ligne lisible a besoin
 * des deux documents, donc il faut les recombiner — et c'est le travail du
 * ViewModel, jamais de l'Activity, qui n'a pas à savoir d'où viennent les
 * données.
 *
 * <p><b>Pourquoi ne pas recopier le trajet dans la réservation</b>, comme on
 * l'a fait pour {@code conducteurId} ? Parce que les deux cas sont opposés.
 * {@code conducteurId} ne change jamais, alors que l'état d'un trajet change
 * — et le seul état que cet écran doit absolument montrer juste est
 * « ce trajet a été annulé ». Une copie figée afficherait précisément
 * l'information périmée que l'utilisateur a besoin de voir changer.
 *
 * <p><b>Le coût, dit franchement :</b> un listener Firestore par trajet
 * distinct. Acceptable ici — ce sont les réservations d'un seul étudiant — et
 * ce serait à revoir pour une liste de grande taille. Les sources sont
 * ajoutées et <b>retirées</b> au fil des changements, donc rien ne s'accumule.
 *
 * <p>{@link MediatorLiveData} est ce qui rend cela sûr : il n'écoute ses
 * sources que lorsqu'il est lui-même observé, donc tous ces listeners
 * s'arrêtent quand l'écran passe en arrière-plan.
 */
public class MesReservationsViewModel extends ViewModel {

    /** Une réservation et le trajet qu'elle visait ({@code null} si disparu). */
    public static final class Ligne {

        private final Reservation reservation;
        @Nullable private final Trajet trajet;

        Ligne(Reservation reservation, @Nullable Trajet trajet) {
            this.reservation = reservation;
            this.trajet = trajet;
        }

        public Reservation getReservation() {
            return reservation;
        }

        @Nullable
        public Trajet getTrajet() {
            return trajet;
        }
    }

    private final TrajetRepository trajetRepository;

    private final MediatorLiveData<Resource<List<Ligne>>> lignes = new MediatorLiveData<>();

    /** Un listener de trajet par trajetId observé, pour pouvoir le retirer. */
    private final Map<String, LiveData<Reponse<Trajet>>> sources = new HashMap<>();
    private final Map<String, Trajet> trajetsConnus = new HashMap<>();

    private List<Reservation> reservations = new ArrayList<>();

    public MesReservationsViewModel() {
        this(new AuthRepository(), new ReservationRepository(), new TrajetRepository());
    }

    MesReservationsViewModel(AuthRepository authRepository,
                             ReservationRepository reservationRepository,
                             TrajetRepository trajetRepository) {

        this.trajetRepository = trajetRepository;

        String uid = authRepository.uidCourant();
        if (uid == null) {
            lignes.setValue(Resource.erreur(R.string.erreur_session_expiree));
            return;
        }

        lignes.setValue(Resource.chargement());
        lignes.addSource(reservationRepository.observerMesReservations(uid),
                this::surReservations);
    }

    public LiveData<Resource<List<Ligne>>> getLignes() {
        return lignes;
    }

    private void surReservations(Reponse<List<Reservation>> reponse) {
        if (reponse.estErreur()) {
            lignes.setValue(Resource.erreur(
                    TraducteurErreur.messagePour(reponse.getErreur()),
                    reponse.getErreur() == null ? null : reponse.getErreur().getMessage()));
            return;
        }

        reservations = reponse.getDonnees() == null
                ? new ArrayList<>() : reponse.getDonnees();
        synchroniserSources();
        recombiner();
    }

    /**
     * Aligne l'ensemble des listeners de trajets sur les réservations reçues :
     * ajoute ceux qui manquent, retire ceux qui ne servent plus.
     *
     * <p>Le retrait n'est pas cosmétique. Sans lui, chaque trajet observé une
     * fois le resterait pour la durée de vie de l'écran, et une réservation
     * annulée puis disparue de la liste laisserait son listener tourner.
     */
    private void synchroniserSources() {
        Set<String> voulus = new HashSet<>();
        for (Reservation reservation : reservations) {
            if (reservation.getTrajetId() != null) {
                voulus.add(reservation.getTrajetId());
            }
        }

        for (String trajetId : voulus) {
            if (sources.containsKey(trajetId)) {
                continue;
            }
            LiveData<Reponse<Trajet>> source = trajetRepository.observerTrajet(trajetId);
            sources.put(trajetId, source);
            lignes.addSource(source, reponse -> {
                if (reponse.getDonnees() != null) {
                    trajetsConnus.put(trajetId, reponse.getDonnees());
                } else {
                    // Absent ou en erreur : on retire ce qu'on croyait savoir
                    // plutôt que d'afficher un trajet qui n'existe plus.
                    trajetsConnus.remove(trajetId);
                }
                recombiner();
            });
        }

        // Collecté d'abord, retiré ensuite : modifier une Map pendant qu'on
        // l'itère lève une ConcurrentModificationException.
        List<String> aRetirer = new ArrayList<>();
        for (String trajetId : sources.keySet()) {
            if (!voulus.contains(trajetId)) {
                aRetirer.add(trajetId);
            }
        }
        for (String trajetId : aRetirer) {
            LiveData<Reponse<Trajet>> source = sources.remove(trajetId);
            if (source != null) {
                lignes.removeSource(source);
            }
            trajetsConnus.remove(trajetId);
        }
    }

    /**
     * Reconstruit les lignes affichées. L'ordre est celui des réservations
     * (le plus récent d'abord), fixé par la requête ; les trajets arrivent
     * dans un ordre imprévisible et ne doivent donc pas le dicter.
     */
    private void recombiner() {
        List<Ligne> resultat = new ArrayList<>(reservations.size());
        for (Reservation reservation : reservations) {
            resultat.add(new Ligne(reservation, trajetsConnus.get(reservation.getTrajetId())));
        }
        lignes.setValue(Resource.succes(resultat));
    }

    /** Le trajet visé par une ligne, pour ouvrir l'écran de détail. */
    @Nullable
    public String trajetIdDe(@NonNull Ligne ligne) {
        return ligne.getReservation().getTrajetId();
    }
}
