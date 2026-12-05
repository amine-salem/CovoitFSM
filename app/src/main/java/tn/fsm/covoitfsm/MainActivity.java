package tn.fsm.covoitfsm;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import tn.fsm.covoitfsm.ui.auth.AuthViewModel;
import tn.fsm.covoitfsm.ui.auth.LoginActivity;
import tn.fsm.covoitfsm.ui.profil.ProfilActivity;
import tn.fsm.covoitfsm.ui.trajets.PublierTrajetActivity;

/**
 * Écran d'accueil, et aiguillage sur l'état d'authentification.
 *
 * <p>Au Milestone 6 il deviendra la recherche et la liste des trajets (F4).
 * Pour l'instant il prouve simplement qu'une session existe et permet de la
 * fermer.
 *
 * <p>L'aiguillage est dans {@code onStart()} et non {@code onCreate()} : après
 * une déconnexion, on revient sur cet écran sans le recréer, et
 * {@code onCreate()} ne serait pas rappelé. Le contrôle doit donc avoir lieu à
 * chaque fois que l'écran redevient visible.
 */
public class MainActivity extends AppCompatActivity {

    private AuthViewModel viewModel;
    private TextView texteSession;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        texteSession = findViewById(R.id.texteSession);

        Button boutonDeconnexion = findViewById(R.id.boutonDeconnexion);
        boutonDeconnexion.setOnClickListener(v -> {
            viewModel.deconnecter();
            allerConnexion();
        });

        // Pas de CLEAR_TASK ici, contrairement a l'aiguillage d'authentification :
        // le profil s'empile normalement au-dessus de l'accueil, et « retour »
        // doit y ramener.
        findViewById(R.id.boutonProfil).setOnClickListener(v ->
                startActivity(new Intent(this, ProfilActivity.class)));

        findViewById(R.id.boutonPublierTrajet).setOnClickListener(v ->
                startActivity(new Intent(this, PublierTrajetActivity.class)));
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!viewModel.estConnecte()) {
            allerConnexion();
            return;
        }
        texteSession.setText(getString(R.string.accueil_connecte, viewModel.emailCourant()));
    }

    private void allerConnexion() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
