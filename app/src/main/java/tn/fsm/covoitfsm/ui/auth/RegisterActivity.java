package tn.fsm.covoitfsm.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import tn.fsm.covoitfsm.MainActivity;
import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.ui.common.Resource;

/**
 * Inscription d'un étudiant (F1 + F2).
 *
 * <p>L'écran collecte en une fois ce qu'il faut pour le compte ET pour le
 * profil : email et mot de passe partent vers Firebase Authentication, nom,
 * ville et téléphone vers Firestore. Les demander en deux temps laisserait
 * exister des comptes sans profil, exactement l'état que
 * {@link AuthViewModel} s'efforce d'éviter.
 */
public class RegisterActivity extends AppCompatActivity {

    private AuthViewModel viewModel;

    private EditText champNom;
    private EditText champEmail;
    private EditText champTelephone;
    private EditText champMotDePasse;
    private Spinner listeVilles;
    private Button boutonInscription;
    private ProgressBar progression;
    private TextView texteErreur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        tn.fsm.covoitfsm.ui.common.Bords.appliquer(findViewById(R.id.racine));

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        champNom = findViewById(R.id.champNom);
        champEmail = findViewById(R.id.champEmail);
        champTelephone = findViewById(R.id.champTelephone);
        champMotDePasse = findViewById(R.id.champMotDePasse);
        listeVilles = findViewById(R.id.listeVilles);
        boutonInscription = findViewById(R.id.boutonInscription);
        progression = findViewById(R.id.progression);
        texteErreur = findViewById(R.id.texteErreur);

        boutonInscription.setOnClickListener(v -> viewModel.inscrire(
                champNom.getText().toString(),
                champEmail.getText().toString(),
                champTelephone.getText().toString(),
                String.valueOf(listeVilles.getSelectedItem()),
                champMotDePasse.getText().toString()));

        findViewById(R.id.lienConnexion).setOnClickListener(v -> finish());

        viewModel.getEtat().observe(this, this::afficher);
    }

    private void afficher(Resource<String> etat) {
        boolean enCours = etat.estChargement();
        progression.setVisibility(enCours ? View.VISIBLE : View.GONE);
        boutonInscription.setEnabled(!enCours);

        if (etat.estErreur()) {
            texteErreur.setText(etat.getMessageErreur());
            texteErreur.setVisibility(View.VISIBLE);
        } else {
            texteErreur.setVisibility(View.GONE);
        }

        if (etat.estSucces()) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
    }
}
