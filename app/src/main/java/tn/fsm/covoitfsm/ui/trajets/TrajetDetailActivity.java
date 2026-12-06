package tn.fsm.covoitfsm.ui.trajets;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.data.firestore.Reponse;
import tn.fsm.covoitfsm.data.model.Reservation;
import tn.fsm.covoitfsm.data.model.Trajet;
import tn.fsm.covoitfsm.data.model.Utilisateur;
import tn.fsm.covoitfsm.ui.common.Resource;

/**
 * Détail d'un trajet (F5), réservation (F6) et annulation (F7).
 */
public class TrajetDetailActivity extends AppCompatActivity {

    public static final String EXTRA_TRAJET_ID = "trajetId";

    private static final Locale FR = Locale.FRENCH;

    private TrajetDetailViewModel viewModel;

    private TextView texteTrajet;
    private TextView texteDate;
    private TextView textePlaces;
    private TextView textePrix;
    private TextView textePointRencontre;
    private TextView texteConducteur;
    private TextView texteTelephone;
    private TextView texteStatutReservation;
    private Button boutonAction;
    private ProgressBar progression;
    private TextView texteErreur;

    @Nullable private Trajet trajetCourant;
    private boolean jaiReserve;

    private final SimpleDateFormat formatDate =
            new SimpleDateFormat("EEEE d MMMM yyyy 'à' HH:mm", FR);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trajet_detail);
        tn.fsm.covoitfsm.ui.common.Bords.appliquer(findViewById(R.id.racine));
        setTitle(R.string.titre_detail);

        texteTrajet = findViewById(R.id.texteTrajet);
        texteDate = findViewById(R.id.texteDate);
        textePlaces = findViewById(R.id.textePlaces);
        textePrix = findViewById(R.id.textePrix);
        textePointRencontre = findViewById(R.id.textePointRencontre);
        texteConducteur = findViewById(R.id.texteConducteur);
        texteTelephone = findViewById(R.id.texteTelephone);
        texteStatutReservation = findViewById(R.id.texteStatutReservation);
        boutonAction = findViewById(R.id.boutonAction);
        progression = findViewById(R.id.progression);
        texteErreur = findViewById(R.id.texteErreur);

        viewModel = new ViewModelProvider(this).get(TrajetDetailViewModel.class);

        String trajetId = getIntent().getStringExtra(EXTRA_TRAJET_ID);
        if (trajetId == null) {
            afficherErreur(R.string.erreur_trajet_introuvable);
            return;
        }
        viewModel.initialiser(trajetId);

        boutonAction.setOnClickListener(v -> {
            if (jaiReserve) {
                viewModel.annuler();
            } else {
                viewModel.reserver();
            }
        });

        viewModel.getTrajet().observe(this, this::afficherTrajet);
        viewModel.getConducteur().observe(this, this::afficherConducteur);
        viewModel.getMaReservation().observe(this, this::afficherMaReservation);
        viewModel.getEtatAction().observe(this, this::afficherAction);
    }

    private void afficherTrajet(Resource<Trajet> etat) {
        progression.setVisibility(etat.estChargement() ? View.VISIBLE : View.GONE);

        if (etat.estErreur()) {
            afficherErreur(etat.getMessageErreur());
            return;
        }
        if (!etat.estSucces() || etat.getDonnees() == null) {
            return;
        }

        texteErreur.setVisibility(View.GONE);
        trajetCourant = etat.getDonnees();

        texteTrajet.setText(getString(R.string.trajet_ligne,
                trajetCourant.getVilleDepart(), trajetCourant.getVilleArrivee()));
        texteDate.setText(trajetCourant.getDateHeure() == null
                ? "" : formatDate.format(trajetCourant.getDateHeure()));
        // Ce compteur descend en direct quand un autre passager réserve :
        // c'est le listener temps réel, pas un rafraîchissement manuel.
        textePlaces.setText(getResources().getQuantityString(
                R.plurals.detail_places_restantes,
                trajetCourant.getPlacesRestantes(),
                trajetCourant.getPlacesRestantes(),
                trajetCourant.getPlacesTotal()));
        textePrix.setText(getString(R.string.detail_prix, trajetCourant.getPrixParPlace()));
        textePointRencontre.setText(getString(R.string.detail_point_rencontre,
                trajetCourant.getPointRencontre()));

        majAction();
    }

    private void afficherConducteur(Resource<Utilisateur> etat) {
        if (etat.estSucces() && etat.getDonnees() != null) {
            texteConducteur.setText(getString(R.string.detail_conducteur,
                    etat.getDonnees().getNom()));
        }
    }

    private void afficherMaReservation(Reponse<Reservation> reponse) {
        Reservation r = reponse.getDonnees();
        jaiReserve = reponse.estPresent() && r != null && r.estConfirmee();
        majAction();
    }

    /**
     * Décide ce que le bouton propose, à partir de l'état réel.
     *
     * <p>Un seul endroit décide, à partir du trajet ET de la réservation. Les
     * laisser se peindre séparément produirait des états incohérents — par
     * exemple « Réserver » encore actif sur un trajet devenu complet.
     */
    private void majAction() {
        if (trajetCourant == null) {
            return;
        }

        if (viewModel.estMonTrajet(trajetCourant)) {
            texteStatutReservation.setText(R.string.detail_votre_trajet);
            texteStatutReservation.setVisibility(View.VISIBLE);
            boutonAction.setVisibility(View.GONE);
            texteTelephone.setVisibility(View.GONE);
            return;
        }

        if (jaiReserve) {
            texteStatutReservation.setText(R.string.detail_vous_avez_reserve);
            texteStatutReservation.setVisibility(View.VISIBLE);
            boutonAction.setText(R.string.action_annuler_reservation);
            boutonAction.setVisibility(View.VISIBLE);
            boutonAction.setEnabled(true);
            // Le numéro devient lisible : la règle de sécurité l'autorise dès
            // qu'une réservation existe. L'affichage arrive au Milestone 9.
            texteTelephone.setVisibility(View.GONE);
            return;
        }

        texteTelephone.setVisibility(View.VISIBLE);
        boolean reservable = trajetCourant.estReservable(new Date());
        boutonAction.setText(R.string.action_reserver);
        boutonAction.setVisibility(View.VISIBLE);
        boutonAction.setEnabled(reservable);

        if (!reservable) {
            texteStatutReservation.setText(trajetCourant.getPlacesRestantes() <= 0
                    ? R.string.detail_complet : R.string.erreur_trajet_termine);
            texteStatutReservation.setVisibility(View.VISIBLE);
        } else {
            texteStatutReservation.setVisibility(View.GONE);
        }
    }

    private void afficherAction(Resource<Boolean> etat) {
        boolean enCours = etat.estChargement();
        progression.setVisibility(enCours ? View.VISIBLE : View.GONE);
        boutonAction.setEnabled(!enCours);

        if (etat.estErreur()) {
            texteErreur.setText(etat.getMessageErreur());
            texteErreur.setVisibility(View.VISIBLE);
            majAction();
            return;
        }
        if (etat.estSucces()) {
            texteErreur.setVisibility(View.GONE);
            Toast.makeText(this,
                    Boolean.TRUE.equals(etat.getDonnees())
                            ? R.string.reservation_confirmee : R.string.reservation_annulee,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void afficherErreur(int message) {
        progression.setVisibility(View.GONE);
        texteTelephone.setVisibility(View.GONE);
        boutonAction.setVisibility(View.GONE);
        texteErreur.setText(message);
        texteErreur.setVisibility(View.VISIBLE);
    }
}
