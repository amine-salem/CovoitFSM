package tn.fsm.covoitfsm.ui.trajets;

import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.data.firestore.Reponse;
import tn.fsm.covoitfsm.data.model.ContactTrajet;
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

    /** Un passager confirmé : sa réservation, et son nom si on a pu le lire. */
    public static final class Passager {

        private final Reservation reservation;
        @Nullable private final String nom;

        Passager(Reservation reservation, @Nullable String nom) {
            this.reservation = reservation;
            this.nom = nom;
        }

        public Reservation getReservation() {
            return reservation;
        }

        @Nullable
        public String getNom() {
            return nom;
        }
    }

    private final AuthRepository authRepository;
    private final ReservationRepository reservationRepository;
    private final TrajetRepository trajetRepository;
    private final UtilisateurRepository utilisateurRepository;

    private final MutableLiveData<String> trajetId = new MutableLiveData<>();
    private final LiveData<Resource<Trajet>> trajet;
    private final LiveData<Resource<Utilisateur>> conducteur;
    private final LiveData<Reponse<Reservation>> maReservation;

    /** Le téléphone du conducteur, seulement si j'ai le droit de le lire (F10). */
    private final LiveData<Reponse<ContactTrajet>> contactConducteur;

    /** Résultat de la dernière action (réserver / annuler). */
    private final MutableLiveData<Resource<Boolean>> etatAction = new MutableLiveData<>();

    /**
     * Résultat de l'annulation du trajet (F9), séparé de {@link #etatAction}.
     *
     * <p>Deux états distincts et non un seul : partager le même porterait deux
     * significations sur une seule valeur, et le message de confirmation
     * (« Place réservée » contre « Trajet annulé ») finirait par être faux dans
     * un cas sur deux.
     */
    private final MutableLiveData<Resource<Boolean>> etatAnnulationTrajet =
            new MutableLiveData<>();

    /** Les passagers confirmés, pour le conducteur seulement (F8). */
    private final MediatorLiveData<Resource<List<Passager>>> passagers =
            new MediatorLiveData<>();

    private final Map<String, LiveData<Reponse<Utilisateur>>> sourcesProfils = new HashMap<>();
    private final Map<String, String> nomsConnus = new HashMap<>();
    private List<Reservation> reservationsPassagers = new ArrayList<>();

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
        this.trajetRepository = trajetRepository;
        this.utilisateurRepository = utilisateurRepository;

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

        // L'identifiant du trajet SI j'y ai une réservation CONFIRMÉE, sinon
        // null — et donc aucune écoute du document de contact.
        //
        // Ce n'est pas une précaution cosmétique. Les règles refusent la
        // lecture à qui n'a pas réservé (D7, D21) : écouter « au cas où »
        // ferait apparaître une erreur de permission à l'écran pour le cas le
        // plus courant — un étudiant qui regarde un trajet avant de réserver.
        //
        // distinctUntilChanged, pour la même raison qu'ailleurs : maReservation
        // réémet à chaque écriture sur la réservation, et sans lui le switchMap
        // relancerait un listener Firestore à chaque fois.
        LiveData<String> trajetOuJaiReserve = Transformations.distinctUntilChanged(
                Transformations.map(maReservation, reponse -> {
                    Reservation r = reponse.getDonnees();
                    return reponse.estPresent() && r != null && r.estConfirmee()
                            ? trajetId.getValue() : null;
                }));

        contactConducteur = Transformations.switchMap(trajetOuJaiReserve, id -> id == null
                ? new MutableLiveData<>(Reponse.absent())
                : trajetRepository.observerContactTrajet(id));

        // L'identifiant du trajet SI j'en suis le conducteur, sinon null.
        //
        // distinctUntilChanged est indispensable : `trajet` émet à chaque
        // décrément de placesRestantes, et sans lui le switchMap ci-dessous
        // relancerait la requête des passagers — donc un nouveau listener
        // Firestore — à chaque réservation d'un tiers.
        LiveData<String> monTrajetId = Transformations.distinctUntilChanged(
                Transformations.map(trajet, r -> {
                    Trajet t = r.getDonnees();
                    return estMonTrajet(t) ? t.getId() : null;
                }));

        passagers.addSource(Transformations.switchMap(monTrajetId, id -> {
            String uid = authRepository.uidCourant();
            if (id == null || uid == null) {
                // Pas mon trajet : liste vide, et surtout aucune requête. La
                // demander quand même serait autorisé mais renverrait zéro
                // document, pour un listener inutile.
                return new MutableLiveData<>(Reponse.present(new ArrayList<>()));
            }
            // Le filtre conducteurId n'est pas décoratif : sans lui, les règles
            // refusent la requête. Voir ReservationRepository.observerPassagers.
            return reservationRepository.observerPassagers(id, uid);
        }), this::surPassagers);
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

    public LiveData<Reponse<ContactTrajet>> getContactConducteur() {
        return contactConducteur;
    }

    public LiveData<Resource<Boolean>> getEtatAction() {
        return etatAction;
    }

    public LiveData<Resource<Boolean>> getEtatAnnulationTrajet() {
        return etatAnnulationTrajet;
    }

    public LiveData<Resource<List<Passager>>> getPassagers() {
        return passagers;
    }

    public boolean estMonTrajet(@Nullable Trajet t) {
        String uid = authRepository.uidCourant();
        return t != null && uid != null && uid.equals(t.getConducteurId());
    }

    // -------------------------------------------------- passagers (F8)

    private void surPassagers(Reponse<List<Reservation>> reponse) {
        if (reponse.estErreur()) {
            passagers.setValue(Resource.erreur(
                    TraducteurErreur.messagePour(reponse.getErreur()),
                    reponse.getErreur() == null ? null : reponse.getErreur().getMessage()));
            return;
        }
        reservationsPassagers = reponse.getDonnees() == null
                ? new ArrayList<>() : reponse.getDonnees();
        synchroniserProfils();
        recombinerPassagers();
    }

    /**
     * Le nom d'un passager vit dans {@code users/{uid}}, pas dans sa
     * réservation — qui ne porte que son identifiant et son téléphone. Il faut
     * donc un listener de profil par passager, ajouté et retiré au fil de la
     * liste.
     *
     * <p>Le profil public est lisible par tout étudiant connecté, donc rien
     * d'exceptionnel côté règles. Le téléphone, lui, vient de la réservation :
     * c'est exactement ce que la décision D7 rend possible — visible par le
     * conducteur, invisible pour les autres.
     */
    private void synchroniserProfils() {
        Set<String> voulus = new HashSet<>();
        for (Reservation reservation : reservationsPassagers) {
            if (reservation.getPassagerId() != null) {
                voulus.add(reservation.getPassagerId());
            }
        }

        for (String uid : voulus) {
            if (sourcesProfils.containsKey(uid)) {
                continue;
            }
            LiveData<Reponse<Utilisateur>> source = utilisateurRepository.observerProfil(uid);
            sourcesProfils.put(uid, source);
            passagers.addSource(source, reponse -> {
                Utilisateur profil = reponse.getDonnees();
                if (profil != null && profil.getNom() != null) {
                    nomsConnus.put(uid, profil.getNom());
                } else {
                    nomsConnus.remove(uid);
                }
                recombinerPassagers();
            });
        }

        List<String> aRetirer = new ArrayList<>();
        for (String uid : sourcesProfils.keySet()) {
            if (!voulus.contains(uid)) {
                aRetirer.add(uid);
            }
        }
        for (String uid : aRetirer) {
            LiveData<Reponse<Utilisateur>> source = sourcesProfils.remove(uid);
            if (source != null) {
                passagers.removeSource(source);
            }
            nomsConnus.remove(uid);
        }
    }

    private void recombinerPassagers() {
        List<Passager> resultat = new ArrayList<>(reservationsPassagers.size());
        for (Reservation reservation : reservationsPassagers) {
            resultat.add(new Passager(reservation, nomsConnus.get(reservation.getPassagerId())));
        }
        passagers.setValue(Resource.succes(resultat));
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
     * Annule le trajet et, en cascade, ses réservations confirmées (F9).
     *
     * <p>Aucune vérification de propriété ici : {@code estAnnulable} décide de
     * l'affichage du bouton, et ce sont les <b>règles de sécurité</b> qui
     * décident réellement. Un contrôle côté client ne protège rien — il rend
     * seulement le refus plus lisible quand il arrive.
     */
    public void annulerTrajet() {
        String id = trajetId.getValue();
        String uid = authRepository.uidCourant();
        if (id == null || uid == null) {
            etatAnnulationTrajet.setValue(Resource.erreur(R.string.erreur_session_expiree));
            return;
        }
        etatAnnulationTrajet.setValue(Resource.chargement());
        trajetRepository.annulerTrajet(id, uid)
                .addOnSuccessListener(ignore ->
                        etatAnnulationTrajet.setValue(Resource.succes(true)))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Annulation du trajet en echec", e);
                    etatAnnulationTrajet.setValue(
                            Resource.erreur(TraducteurErreur.messagePour(e), e.getMessage()));
                });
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
