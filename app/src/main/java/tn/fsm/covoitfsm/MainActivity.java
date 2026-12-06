package tn.fsm.covoitfsm;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import tn.fsm.covoitfsm.data.model.Trajet;
import tn.fsm.covoitfsm.ui.auth.AuthViewModel;
import tn.fsm.covoitfsm.ui.auth.LoginActivity;
import tn.fsm.covoitfsm.ui.common.Resource;
import tn.fsm.covoitfsm.ui.profil.ProfilActivity;
import tn.fsm.covoitfsm.ui.reservations.MesReservationsActivity;
import tn.fsm.covoitfsm.ui.trajets.MesTrajetsActivity;
import tn.fsm.covoitfsm.ui.trajets.PublierTrajetActivity;
import tn.fsm.covoitfsm.ui.trajets.RechercheViewModel;
import tn.fsm.covoitfsm.ui.trajets.TrajetAdapter;
import tn.fsm.covoitfsm.ui.trajets.TrajetDetailActivity;

/**
 * Accueil : recherche et liste des trajets (F4), et aiguillage sur l'état
 * d'authentification.
 */
public class MainActivity extends AppCompatActivity {

    private static final Locale FR = Locale.FRENCH;

    private AuthViewModel authViewModel;
    private RechercheViewModel rechercheViewModel;

    private Spinner filtreDepart;
    private Spinner filtreArrivee;
    private Button boutonFiltreDate;
    private ProgressBar progression;
    private TextView texteVide;
    private TextView texteErreur;
    private RecyclerView listeTrajets;
    private TrajetAdapter adaptateur;

    private final SimpleDateFormat formatJour = new SimpleDateFormat("d MMMM yyyy", FR);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setTitle(R.string.titre_recherche);
        tn.fsm.covoitfsm.ui.common.Bords.appliquer(findViewById(R.id.racine));

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        rechercheViewModel = new ViewModelProvider(this).get(RechercheViewModel.class);

        filtreDepart = findViewById(R.id.filtreDepart);
        filtreArrivee = findViewById(R.id.filtreArrivee);
        boutonFiltreDate = findViewById(R.id.boutonFiltreDate);
        progression = findViewById(R.id.progression);
        texteVide = findViewById(R.id.texteVide);
        texteErreur = findViewById(R.id.texteErreur);
        listeTrajets = findViewById(R.id.listeTrajets);

        preparerFiltresVilles();
        preparerListe();

        boutonFiltreDate.setOnClickListener(v -> choisirOuEffacerJour());
        findViewById(R.id.boutonRechercher).setOnClickListener(v -> lancerRecherche());

        rechercheViewModel.getJourChoisi().observe(this, this::afficherJour);
        rechercheViewModel.getResultats().observe(this, this::afficherResultats);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!authViewModel.estConnecte()) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
    }

    /**
     * Construit les listes de filtres à partir de {@code R.array.villes} en y
     * ajoutant « Toutes les villes » en tête.
     *
     * <p>Une seconde ressource contenant les villes plus cette entrée aurait
     * été plus simple à écrire, et aurait créé deux listes à maintenir. Une
     * ville ajoutée dans l'une et oubliée dans l'autre produirait des trajets
     * publiables mais introuvables.
     */
    private void preparerFiltresVilles() {
        List<String> options = new ArrayList<>();
        options.add(getString(R.string.filtre_toutes_villes));
        options.addAll(List.of(getResources().getStringArray(R.array.villes)));

        for (Spinner spinner : new Spinner[]{filtreDepart, filtreArrivee}) {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    this, android.R.layout.simple_spinner_item, options);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spinner.setAdapter(adapter);
        }
    }

    private void preparerListe() {
        adaptateur = new TrajetAdapter(this::ouvrirDetail);
        listeTrajets.setLayoutManager(new LinearLayoutManager(this));
        listeTrajets.addItemDecoration(
                new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        listeTrajets.setAdapter(adaptateur);
    }

    private void ouvrirDetail(Trajet trajet) {
        Intent intent = new Intent(this, TrajetDetailActivity.class);
        // On transmet l'identifiant, pas l'objet : l'écran de détail observe
        // le trajet en temps réel et doit donc partir de la source, pas d'une
        // copie déjà périmée au moment où elle arrive.
        intent.putExtra(TrajetDetailActivity.EXTRA_TRAJET_ID, trajet.getId());
        startActivity(intent);
    }

    private void lancerRecherche() {
        rechercheViewModel.rechercher(
                villeSelectionnee(filtreDepart), villeSelectionnee(filtreArrivee));
    }

    /** {@code null} quand « Toutes les villes » est choisi : pas de filtre. */
    @Nullable
    private String villeSelectionnee(Spinner spinner) {
        return spinner.getSelectedItemPosition() == 0
                ? null : String.valueOf(spinner.getSelectedItem());
    }

    private void choisirOuEffacerJour() {
        if (rechercheViewModel.getJourChoisi().getValue() != null) {
            rechercheViewModel.choisirJour(null);
            lancerRecherche();
            return;
        }
        Calendar c = Calendar.getInstance();
        DatePickerDialog dialogue = new DatePickerDialog(this, (picker, annee, mois, jour) -> {
            Calendar choisi = Calendar.getInstance();
            choisi.set(annee, mois, jour, 0, 0, 0);
            rechercheViewModel.choisirJour(choisi.getTimeInMillis());
            lancerRecherche();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dialogue.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialogue.show();
    }

    private void afficherJour(@Nullable Long millisecondes) {
        boutonFiltreDate.setText(millisecondes == null
                ? getString(R.string.filtre_toutes_dates)
                : getString(R.string.filtre_date, formatJour.format(new Date(millisecondes))));
    }

    private void afficherResultats(Resource<List<Trajet>> etat) {
        progression.setVisibility(etat.estChargement() ? View.VISIBLE : View.GONE);

        if (etat.estErreur()) {
            listeTrajets.setVisibility(View.GONE);
            texteVide.setVisibility(View.GONE);
            texteErreur.setText(etat.getMessageErreur());
            texteErreur.setVisibility(View.VISIBLE);
            return;
        }

        texteErreur.setVisibility(View.GONE);

        if (!etat.estSucces()) {
            return;
        }

        // Succès vide et erreur sont deux états distincts, affichés par deux
        // vues distinctes : une recherche sans résultat n'est pas une panne.
        boolean vide = etat.estVide();
        texteVide.setVisibility(vide ? View.VISIBLE : View.GONE);
        listeTrajets.setVisibility(vide ? View.GONE : View.VISIBLE);
        adaptateur.remplacer(etat.getDonnees() == null ? new ArrayList<>() : etat.getDonnees());
    }

    @Override
    public boolean onCreateOptionsMenu(@NonNull Menu menu) {
        getMenuInflater().inflate(R.menu.menu_principal, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menuPublier) {
            startActivity(new Intent(this, PublierTrajetActivity.class));
            return true;
        }
        if (id == R.id.menuMesTrajets) {
            startActivity(new Intent(this, MesTrajetsActivity.class));
            return true;
        }
        if (id == R.id.menuMesReservations) {
            startActivity(new Intent(this, MesReservationsActivity.class));
            return true;
        }
        if (id == R.id.menuProfil) {
            startActivity(new Intent(this, ProfilActivity.class));
            return true;
        }
        if (id == R.id.menuDeconnexion) {
            authViewModel.deconnecter();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
