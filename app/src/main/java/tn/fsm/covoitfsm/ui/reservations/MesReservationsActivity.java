package tn.fsm.covoitfsm.ui.reservations;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.ui.common.Bords;
import tn.fsm.covoitfsm.ui.common.Resource;
import tn.fsm.covoitfsm.ui.trajets.TrajetDetailActivity;

/**
 * « Mes réservations » (F8) : les places que le passager connecté a réservées.
 *
 * <p>Temps réel de bout en bout, et c'est ici que cela se voit le mieux :
 * quand un conducteur annule son trajet, la cascade écrit la réservation du
 * passager, le listener se déclenche et la ligne passe à « Trajet annulé »
 * sous ses yeux, sans rafraîchissement.
 */
public class MesReservationsActivity extends AppCompatActivity {

    private MesReservationsViewModel viewModel;

    private ProgressBar progression;
    private TextView texteVide;
    private TextView texteErreur;
    private RecyclerView liste;
    private ReservationAdapter adaptateur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_liste);
        setTitle(R.string.titre_mes_reservations);

        // Android 15 dessine bord à bord : sans cet appel, le contenu passe
        // sous les barres système.
        Bords.appliquer(findViewById(R.id.racine));

        viewModel = new ViewModelProvider(this).get(MesReservationsViewModel.class);

        progression = findViewById(R.id.progression);
        texteVide = findViewById(R.id.texteVide);
        texteErreur = findViewById(R.id.texteErreur);
        liste = findViewById(R.id.liste);

        texteVide.setText(R.string.etat_aucune_reservation);

        adaptateur = new ReservationAdapter(this::ouvrirTrajet);
        liste.setLayoutManager(new LinearLayoutManager(this));
        liste.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        liste.setAdapter(adaptateur);

        viewModel.getLignes().observe(this, this::afficher);
    }

    private void ouvrirTrajet(MesReservationsViewModel.Ligne ligne) {
        String trajetId = viewModel.trajetIdDe(ligne);
        if (trajetId == null) {
            return;
        }
        Intent intent = new Intent(this, TrajetDetailActivity.class);
        intent.putExtra(TrajetDetailActivity.EXTRA_TRAJET_ID, trajetId);
        startActivity(intent);
    }

    private void afficher(Resource<List<MesReservationsViewModel.Ligne>> etat) {
        progression.setVisibility(etat.estChargement() ? View.VISIBLE : View.GONE);

        if (etat.estErreur()) {
            liste.setVisibility(View.GONE);
            texteVide.setVisibility(View.GONE);
            texteErreur.setText(etat.getMessageErreur());
            texteErreur.setVisibility(View.VISIBLE);
            return;
        }

        texteErreur.setVisibility(View.GONE);

        if (!etat.estSucces()) {
            return;
        }

        boolean vide = etat.estVide();
        texteVide.setVisibility(vide ? View.VISIBLE : View.GONE);
        liste.setVisibility(vide ? View.GONE : View.VISIBLE);
        adaptateur.remplacer(etat.getDonnees() == null ? new ArrayList<>() : etat.getDonnees());
    }
}
