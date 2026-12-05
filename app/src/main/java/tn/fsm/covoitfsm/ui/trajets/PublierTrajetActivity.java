package tn.fsm.covoitfsm.ui.trajets;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.ui.common.Resource;

/**
 * Publication d'un trajet par un conducteur (F3).
 */
public class PublierTrajetActivity extends AppCompatActivity {

    private static final Locale FR = Locale.FRENCH;

    private PublierTrajetViewModel viewModel;

    private Spinner listeVilleDepart;
    private Spinner listeVilleArrivee;
    private Button boutonDate;
    private Button boutonHeure;
    private EditText champPlaces;
    private EditText champPrix;
    private EditText champPointRencontre;
    private Button boutonPublier;
    private ProgressBar progression;
    private TextView texteErreur;

    private final SimpleDateFormat formatDate = new SimpleDateFormat("EEEE d MMMM yyyy", FR);
    private final SimpleDateFormat formatHeure = new SimpleDateFormat("HH:mm", FR);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_publier_trajet);
        tn.fsm.covoitfsm.ui.common.Bords.appliquer(findViewById(R.id.racine));
        setTitle(R.string.titre_publier);

        viewModel = new ViewModelProvider(this).get(PublierTrajetViewModel.class);

        listeVilleDepart = findViewById(R.id.listeVilleDepart);
        listeVilleArrivee = findViewById(R.id.listeVilleArrivee);
        boutonDate = findViewById(R.id.boutonDate);
        boutonHeure = findViewById(R.id.boutonHeure);
        champPlaces = findViewById(R.id.champPlaces);
        champPrix = findViewById(R.id.champPrix);
        champPointRencontre = findViewById(R.id.champPointRencontre);
        boutonPublier = findViewById(R.id.boutonPublier);
        progression = findViewById(R.id.progression);
        texteErreur = findViewById(R.id.texteErreur);

        boutonDate.setOnClickListener(v -> ouvrirSelecteurDate());
        boutonHeure.setOnClickListener(v -> ouvrirSelecteurHeure());

        boutonPublier.setOnClickListener(v -> viewModel.publier(
                String.valueOf(listeVilleDepart.getSelectedItem()),
                String.valueOf(listeVilleArrivee.getSelectedItem()),
                champPlaces.getText().toString(),
                champPrix.getText().toString(),
                champPointRencontre.getText().toString()));

        viewModel.getDateHeure().observe(this, this::afficherDateHeure);
        viewModel.getEtat().observe(this, this::afficherEtat);
    }

    private void afficherDateHeure(Long millisecondes) {
        Date date = new Date(millisecondes);
        boutonDate.setText(getString(R.string.action_choisir_date, formatDate.format(date)));
        boutonHeure.setText(getString(R.string.action_choisir_heure, formatHeure.format(date)));
    }

    private void ouvrirSelecteurDate() {
        Calendar c = Calendar.getInstance();
        Long actuel = viewModel.getDateHeure().getValue();
        if (actuel != null) {
            c.setTimeInMillis(actuel);
        }
        DatePickerDialog dialogue = new DatePickerDialog(this,
                (picker, annee, mois, jour) -> viewModel.choisirDate(annee, mois, jour),
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        // Interdire le passé dans le sélecteur lui-même : empêcher une saisie
        // invalide vaut mieux que l'expliquer après coup.
        dialogue.getDatePicker().setMinDate(System.currentTimeMillis());
        dialogue.show();
    }

    private void ouvrirSelecteurHeure() {
        Calendar c = Calendar.getInstance();
        Long actuel = viewModel.getDateHeure().getValue();
        if (actuel != null) {
            c.setTimeInMillis(actuel);
        }
        new TimePickerDialog(this,
                (picker, heure, minute) -> viewModel.choisirHeure(heure, minute),
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE),
                true /* format 24 h, usuel en France et en Tunisie */).show();
    }

    private void afficherEtat(Resource<Boolean> etat) {
        boolean enCours = etat.estChargement();
        progression.setVisibility(enCours ? View.VISIBLE : View.GONE);
        boutonPublier.setEnabled(!enCours);

        if (etat.estErreur()) {
            texteErreur.setText(etat.getMessageErreur());
            texteErreur.setVisibility(View.VISIBLE);
            return;
        }

        texteErreur.setVisibility(View.GONE);

        if (etat.estSucces()) {
            Toast.makeText(this, R.string.trajet_publie, Toast.LENGTH_SHORT).show();
            finish();
        }
    }
}
