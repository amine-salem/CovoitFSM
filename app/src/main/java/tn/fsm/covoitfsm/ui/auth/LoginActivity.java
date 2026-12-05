package tn.fsm.covoitfsm.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import tn.fsm.covoitfsm.MainActivity;
import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.ui.common.Resource;

/**
 * Connexion par email et mot de passe (F1).
 *
 * <p>Cette Activity ne connaît ni Firebase, ni Firestore, ni la moindre règle
 * métier. Elle fait trois choses : lire des champs, publier l'intention de
 * l'utilisateur au {@link AuthViewModel}, et peindre l'état qu'il renvoie.
 */
public class LoginActivity extends AppCompatActivity {

    private AuthViewModel viewModel;

    private EditText champEmail;
    private EditText champMotDePasse;
    private Button boutonConnexion;
    private ProgressBar progression;
    private TextView texteErreur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        tn.fsm.covoitfsm.ui.common.Bords.appliquer(findViewById(R.id.racine));

        // ViewModelProvider rend le ViewModel au lieu d'en créer un nouveau
        // quand l'Activity est recréée (rotation). C'est tout l'intérêt : une
        // connexion en cours n'est pas relancée et son résultat n'est pas perdu.
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        champEmail = findViewById(R.id.champEmail);
        champMotDePasse = findViewById(R.id.champMotDePasse);
        boutonConnexion = findViewById(R.id.boutonConnexion);
        progression = findViewById(R.id.progression);
        texteErreur = findViewById(R.id.texteErreur);

        boutonConnexion.setOnClickListener(v -> viewModel.connecter(
                champEmail.getText().toString(),
                champMotDePasse.getText().toString()));

        findViewById(R.id.lienInscription).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        viewModel.getEtat().observe(this, this::afficher);
    }

    /**
     * Un seul endroit peint l'écran, à partir d'un seul état. C'est ce qui
     * évite le bug classique où le spinner reste affiché par-dessus un message
     * d'erreur parce que deux callbacks ont écrit chacun de leur côté.
     */
    private void afficher(Resource<String> etat) {
        boolean enCours = etat.estChargement();
        progression.setVisibility(enCours ? View.VISIBLE : View.GONE);
        boutonConnexion.setEnabled(!enCours);

        if (etat.estErreur()) {
            texteErreur.setText(etat.getMessageErreur());
            texteErreur.setVisibility(View.VISIBLE);
        } else {
            texteErreur.setVisibility(View.GONE);
        }

        if (etat.estSucces()) {
            allerAccueil();
        }
    }

    private void allerAccueil() {
        Intent intent = new Intent(this, MainActivity.class);
        // CLEAR_TOP + NEW_TASK vide la pile : appuyer sur « retour » depuis
        // l'accueil ne doit pas ramener sur l'écran de connexion d'un compte
        // auquel on vient justement de se connecter.
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
