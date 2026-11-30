package tn.fsm.covoitfsm;

import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Source;

import tn.fsm.covoitfsm.data.firestore.CheminsFirestore;

/**
 * Écran d'accueil provisoire.
 *
 * <p>Au Milestone 6 il deviendra la recherche et la liste des trajets (F4).
 * Pour l'instant il ne sert qu'au test de connexion Firestore du Milestone 2.
 *
 * <p>Noter ce que ce code ne fait PAS : il n'y a encore ni ViewModel ni
 * repository. C'est assumé pour un diagnostic jetable, mais ce sera corrigé
 * dès le premier vrai écran — une Activity qui appelle Firestore directement
 * est exactement ce que l'architecture (D1) interdit.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "CovoitFSM";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        testerConnexionFirestore();
    }

    /**
     * Vérifie que l'application parle bien AU BON projet Firebase.
     *
     * <p>La lecture est forcée sur {@link Source#SERVER}. Par défaut Firestore
     * répondrait volontiers depuis son cache local, et le test « réussirait »
     * sans qu'un seul octet ait quitté l'appareil — un test qui ne peut pas
     * échouer ne prouve rien.
     *
     * <p>Avec des règles en mode production, le résultat ATTENDU est
     * {@code PERMISSION_DENIED}. C'est une bonne nouvelle : cela prouve que la
     * requête a atteint les serveurs de Google, qu'ils ont trouvé le projet, et
     * que les règles font leur travail. Une erreur {@code UNAVAILABLE}
     * signifierait au contraire un problème de réseau ou de configuration.
     */
    private void testerConnexionFirestore() {
        final TextView texte = findViewById(R.id.texteBienvenue);
        texte.setText(R.string.diagnostic_en_cours);

        FirebaseFirestore.getInstance()
                .collection(CheminsFirestore.TRAJETS)
                .limit(1)
                .get(Source.SERVER)
                .addOnSuccessListener(this, instantane -> {
                    Log.i(TAG, "Firestore OK, documents=" + instantane.size());
                    texte.setText(getString(R.string.diagnostic_ok, instantane.size()));
                })
                .addOnFailureListener(this, erreur -> {
                    Log.w(TAG, "Lecture Firestore refusée ou impossible", erreur);
                    texte.setText(messagePour(erreur));
                });
    }

    private String messagePour(Exception erreur) {
        if (erreur instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code code =
                    ((FirebaseFirestoreException) erreur).getCode();
            if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return getString(R.string.diagnostic_refus_regles);
            }
            if (code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                return getString(R.string.diagnostic_injoignable);
            }
            return getString(R.string.diagnostic_autre_erreur, code.name());
        }
        return getString(R.string.diagnostic_autre_erreur, String.valueOf(erreur.getMessage()));
    }
}
