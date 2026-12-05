package tn.fsm.covoitfsm.ui.profil;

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

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.ui.common.Resource;

/**
 * Consultation et modification du profil étudiant (F2).
 *
 * <p>Comme les autres écrans, cette Activity n'importe aucune classe Firebase.
 * Elle observe un état et le peint.
 */
public class ProfilActivity extends AppCompatActivity {

    private ProfilViewModel viewModel;

    private View groupeFormulaire;
    private EditText champNom;
    private EditText champTelephone;
    private Spinner listeVilles;
    private Button boutonEnregistrer;
    private ProgressBar progression;
    private TextView texteErreur;

    private String[] villes;

    /**
     * Évite d'écraser la saisie en cours. Le profil est observé en TEMPS RÉEL :
     * si on recopiait chaque mise à jour dans les champs, une modification
     * arrivant pendant la frappe effacerait ce que l'utilisateur est en train
     * d'écrire. On ne pré-remplit donc qu'une fois.
     */
    private boolean champsRemplis;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profil);
        tn.fsm.covoitfsm.ui.common.Bords.appliquer(findViewById(R.id.racine));
        setTitle(R.string.titre_profil);

        viewModel = new ViewModelProvider(this).get(ProfilViewModel.class);
        villes = getResources().getStringArray(R.array.villes);

        groupeFormulaire = findViewById(R.id.groupeFormulaire);
        champNom = findViewById(R.id.champNom);
        champTelephone = findViewById(R.id.champTelephone);
        listeVilles = findViewById(R.id.listeVilles);
        boutonEnregistrer = findViewById(R.id.boutonEnregistrer);
        progression = findViewById(R.id.progression);
        texteErreur = findViewById(R.id.texteErreur);

        boutonEnregistrer.setOnClickListener(v -> viewModel.enregistrer(
                champNom.getText().toString(),
                String.valueOf(listeVilles.getSelectedItem()),
                champTelephone.getText().toString()));

        viewModel.getEtat().observe(this, this::afficherProfil);
        viewModel.getEtatEnregistrement().observe(this, this::afficherEnregistrement);
    }

    private void afficherProfil(Resource<ProfilViewModel.ProfilAffiche> etat) {
        progression.setVisibility(etat.estChargement() ? View.VISIBLE : View.GONE);

        if (etat.estErreur()) {
            groupeFormulaire.setVisibility(View.GONE);
            texteErreur.setText(etat.getMessageErreur());
            texteErreur.setVisibility(View.VISIBLE);
            return;
        }

        if (!etat.estSucces() || etat.getDonnees() == null) {
            return;
        }

        texteErreur.setVisibility(View.GONE);
        groupeFormulaire.setVisibility(View.VISIBLE);

        if (!champsRemplis) {
            ProfilViewModel.ProfilAffiche profil = etat.getDonnees();
            champNom.setText(profil.getNom());
            champTelephone.setText(profil.getTelephone());
            listeVilles.setSelection(positionDeLaVille(profil.getVille()));
            champsRemplis = true;
        }
    }

    private void afficherEnregistrement(Resource<Boolean> etat) {
        boolean enCours = etat.estChargement();
        progression.setVisibility(enCours ? View.VISIBLE : View.GONE);
        boutonEnregistrer.setEnabled(!enCours);

        if (etat.estErreur()) {
            texteErreur.setText(etat.getMessageErreur());
            texteErreur.setVisibility(View.VISIBLE);
            return;
        }

        if (etat.estSucces()) {
            texteErreur.setVisibility(View.GONE);
            Toast.makeText(this, R.string.profil_enregistre, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Retrouve la position d'une ville dans le Spinner.
     *
     * <p>Si la ville enregistrée n'est plus dans la liste — parce que le
     * tableau a changé depuis l'inscription — on retombe sur la première
     * entrée plutôt que de laisser le Spinner dans un état incohérent.
     */
    private int positionDeLaVille(String ville) {
        for (int i = 0; i < villes.length; i++) {
            if (villes[i].equals(ville)) {
                return i;
            }
        }
        return 0;
    }
}
