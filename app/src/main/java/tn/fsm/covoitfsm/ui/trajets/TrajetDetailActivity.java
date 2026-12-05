package tn.fsm.covoitfsm.ui.trajets;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import java.text.SimpleDateFormat;
import java.util.Locale;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.data.model.Trajet;
import tn.fsm.covoitfsm.data.model.Utilisateur;
import tn.fsm.covoitfsm.ui.common.Resource;

/**
 * Détail d'un trajet (F5). Le bouton « Réserver » arrive au Milestone 7.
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
    private ProgressBar progression;
    private TextView texteErreur;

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
        progression = findViewById(R.id.progression);
        texteErreur = findViewById(R.id.texteErreur);

        viewModel = new ViewModelProvider(this).get(TrajetDetailViewModel.class);

        String trajetId = getIntent().getStringExtra(EXTRA_TRAJET_ID);
        if (trajetId == null) {
            afficherErreur(R.string.erreur_trajet_introuvable);
            return;
        }
        viewModel.initialiser(trajetId);

        viewModel.getTrajet().observe(this, this::afficherTrajet);
        viewModel.getConducteur().observe(this, this::afficherConducteur);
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
        Trajet trajet = etat.getDonnees();

        texteTrajet.setText(getString(R.string.trajet_ligne,
                trajet.getVilleDepart(), trajet.getVilleArrivee()));
        texteDate.setText(trajet.getDateHeure() == null
                ? "" : formatDate.format(trajet.getDateHeure()));
        // Mis à jour en direct : la transaction de réservation du Milestone 7
        // fera diminuer ce nombre sans que l'écran ait à redemander quoi que
        // ce soit.
        textePlaces.setText(getResources().getQuantityString(
                R.plurals.detail_places_restantes,
                trajet.getPlacesRestantes(),
                trajet.getPlacesRestantes(),
                trajet.getPlacesTotal()));
        textePrix.setText(getString(R.string.detail_prix, trajet.getPrixParPlace()));
        textePointRencontre.setText(getString(R.string.detail_point_rencontre,
                trajet.getPointRencontre()));
    }

    private void afficherConducteur(Resource<Utilisateur> etat) {
        if (etat.estSucces() && etat.getDonnees() != null) {
            texteConducteur.setText(getString(R.string.detail_conducteur,
                    etat.getDonnees().getNom()));
        }
        // Un profil de conducteur illisible n'empêche pas d'afficher le
        // trajet : on laisse la ligne vide plutôt que de bloquer l'écran.
    }

    private void afficherErreur(int message) {
        progression.setVisibility(View.GONE);
        texteTelephone.setVisibility(View.GONE);
        texteErreur.setText(message);
        texteErreur.setVisibility(View.VISIBLE);
    }
}
