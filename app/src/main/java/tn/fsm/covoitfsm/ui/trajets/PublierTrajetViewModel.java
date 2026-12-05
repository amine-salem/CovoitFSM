package tn.fsm.covoitfsm.ui.trajets;

import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Calendar;
import java.util.Date;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.data.model.Trajet;
import tn.fsm.covoitfsm.data.repository.AuthRepository;
import tn.fsm.covoitfsm.data.repository.TrajetRepository;
import tn.fsm.covoitfsm.ui.common.Resource;
import tn.fsm.covoitfsm.ui.common.TraducteurErreur;
import tn.fsm.covoitfsm.util.Validation;

/**
 * État de l'écran de publication d'un trajet (F3).
 *
 * <p>La date et l'heure choisies vivent ici, et non dans l'Activity : une
 * rotation d'écran détruit l'Activity, et un {@code Calendar} rangé dans un
 * champ d'Activity serait réinitialisé. L'utilisateur verrait sa saisie
 * disparaître pour avoir tourné son téléphone.
 */
public class PublierTrajetViewModel extends ViewModel {

    private static final String TAG = "CovoitFSM";

    private final AuthRepository authRepository;
    private final TrajetRepository trajetRepository;

    private final MutableLiveData<Resource<Boolean>> etat = new MutableLiveData<>();
    private final MutableLiveData<Long> dateHeure = new MutableLiveData<>();

    /** Date et heure en cours de composition, par défaut demain à 08:00. */
    private final Calendar calendrier = Calendar.getInstance();

    public PublierTrajetViewModel() {
        this(new AuthRepository(), new TrajetRepository());
    }

    PublierTrajetViewModel(AuthRepository authRepository, TrajetRepository trajetRepository) {
        this.authRepository = authRepository;
        this.trajetRepository = trajetRepository;

        calendrier.add(Calendar.DAY_OF_MONTH, 1);
        calendrier.set(Calendar.HOUR_OF_DAY, 8);
        calendrier.set(Calendar.MINUTE, 0);
        calendrier.set(Calendar.SECOND, 0);
        calendrier.set(Calendar.MILLISECOND, 0);
        dateHeure.setValue(calendrier.getTimeInMillis());
    }

    public LiveData<Resource<Boolean>> getEtat() {
        return etat;
    }

    /** Millisecondes de la date choisie, pour l'affichage et les sélecteurs. */
    public LiveData<Long> getDateHeure() {
        return dateHeure;
    }

    public void choisirDate(int annee, int mois, int jour) {
        calendrier.set(Calendar.YEAR, annee);
        calendrier.set(Calendar.MONTH, mois);
        calendrier.set(Calendar.DAY_OF_MONTH, jour);
        dateHeure.setValue(calendrier.getTimeInMillis());
    }

    public void choisirHeure(int heure, int minute) {
        calendrier.set(Calendar.HOUR_OF_DAY, heure);
        calendrier.set(Calendar.MINUTE, minute);
        calendrier.set(Calendar.SECOND, 0);
        calendrier.set(Calendar.MILLISECOND, 0);
        dateHeure.setValue(calendrier.getTimeInMillis());
    }

    /**
     * Publie le trajet après validation.
     *
     * @param places texte brut du champ, converti ici : une saisie non
     *               numérique est une erreur de validation, pas un plantage
     */
    public void publier(String villeDepart,
                        String villeArrivee,
                        String places,
                        String prix,
                        String pointRencontre) {

        Integer nbPlaces = Validation.nombreEntier(places);
        Double montant = Validation.nombreDecimal(prix);

        @StringRes int erreur = valider(villeDepart, villeArrivee, nbPlaces, montant, pointRencontre);
        if (erreur != 0) {
            etat.setValue(Resource.erreur(erreur));
            return;
        }

        String uid = authRepository.uidCourant();
        if (uid == null) {
            etat.setValue(Resource.erreur(R.string.erreur_session_expiree));
            return;
        }

        Trajet trajet = new Trajet();
        trajet.setConducteurId(uid);
        trajet.setVilleDepart(villeDepart);
        trajet.setVilleArrivee(villeArrivee);
        trajet.setDateHeure(new Date(calendrier.getTimeInMillis()));
        trajet.setPlacesTotal(nbPlaces);
        // L'invariant de départ, imposé aussi par les règles de sécurité :
        // un trajet naît avec toutes ses places libres.
        trajet.setPlacesRestantes(nbPlaces);
        trajet.setPrixParPlace(montant);
        trajet.setPointRencontre(pointRencontre.trim());
        trajet.setStatut(Trajet.STATUT_ACTIF);

        etat.setValue(Resource.chargement());
        trajetRepository.publier(uid, trajet)
                .addOnSuccessListener(ignore -> etat.setValue(Resource.succes(true)))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Publication en echec", e);
                    if (e instanceof TrajetRepository.TelephoneManquantException) {
                        etat.setValue(Resource.erreur(R.string.erreur_telephone_profil));
                    } else {
                        etat.setValue(Resource.erreur(TraducteurErreur.messagePour(e), e.getMessage()));
                    }
                });
    }

    @StringRes
    private int valider(String villeDepart,
                        String villeArrivee,
                        @Nullable Integer places,
                        @Nullable Double prix,
                        String pointRencontre) {

        if (!Validation.villesValides(villeDepart, villeArrivee)) {
            return R.string.erreur_villes_identiques;
        }
        // La date est comparée à l'instant courant ici, et de nouveau à
        // request.time dans les règles : l'horloge de l'appareil n'est pas
        // digne de confiance, mais l'utilisateur mérite un message immédiat.
        if (!Validation.dateFuture(new Date(calendrier.getTimeInMillis()), new Date())) {
            return R.string.erreur_date_passee;
        }
        if (places == null || !Validation.nombrePlacesValide(places)) {
            return R.string.erreur_places_invalide;
        }
        if (prix == null || !Validation.prixValide(prix)) {
            return R.string.erreur_prix_invalide;
        }
        if (!Validation.champRempli(pointRencontre)) {
            return R.string.erreur_point_rencontre;
        }
        return 0;
    }
}
