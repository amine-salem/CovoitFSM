package tn.fsm.covoitfsm.ui.trajets;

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
import tn.fsm.covoitfsm.data.model.Trajet;
import tn.fsm.covoitfsm.ui.common.Bords;
import tn.fsm.covoitfsm.ui.common.Resource;

/**
 * « Mes trajets » (F8) : les trajets publiés par le conducteur connecté.
 *
 * <p>Réutilise {@link TrajetAdapter} et {@code item_trajet.xml}, donc les
 * trajets se présentent partout de la même façon. La seule différence visible
 * est la ligne de statut, qui ne s'affiche que pour un trajet annulé ou passé
 * — cas qui n'arrivent jamais dans les résultats de recherche.
 *
 * <p>Ouvrir un trajet mène à {@link TrajetDetailActivity}, où le conducteur
 * trouve ses passagers et le bouton d'annulation. Rien n'est dupliqué ici :
 * l'écran de détail sait déjà qui regarde.
 */
public class MesTrajetsActivity extends AppCompatActivity {

    private MesTrajetsViewModel viewModel;

    private ProgressBar progression;
    private TextView texteVide;
    private TextView texteErreur;
    private RecyclerView liste;
    private TrajetAdapter adaptateur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_liste);
        setTitle(R.string.titre_mes_trajets);

        // Android 15 dessine bord à bord : sans cet appel, le contenu passe
        // sous les barres système. Tout nouvel écran doit le faire.
        Bords.appliquer(findViewById(R.id.racine));

        viewModel = new ViewModelProvider(this).get(MesTrajetsViewModel.class);

        progression = findViewById(R.id.progression);
        texteVide = findViewById(R.id.texteVide);
        texteErreur = findViewById(R.id.texteErreur);
        liste = findViewById(R.id.liste);

        // La mise en page est partagée avec « Mes réservations », donc le
        // message de liste vide appartient à l'écran, pas au XML.
        texteVide.setText(R.string.etat_aucun_trajet_publie);

        adaptateur = new TrajetAdapter(this::ouvrirDetail);
        liste.setLayoutManager(new LinearLayoutManager(this));
        liste.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        liste.setAdapter(adaptateur);

        viewModel.getTrajets().observe(this, this::afficher);
    }

    private void ouvrirDetail(Trajet trajet) {
        Intent intent = new Intent(this, TrajetDetailActivity.class);
        // L'identifiant, pas l'objet : l'écran de détail observe le trajet en
        // temps réel et doit partir de la source, pas d'une copie déjà
        // périmée au moment où elle arrive.
        intent.putExtra(TrajetDetailActivity.EXTRA_TRAJET_ID, trajet.getId());
        startActivity(intent);
    }

    private void afficher(Resource<List<Trajet>> etat) {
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
