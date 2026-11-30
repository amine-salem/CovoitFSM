package tn.fsm.covoitfsm;

import android.app.Application;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.PersistentCacheSettings;

/**
 * Point d'entrée du processus, avant toute Activity.
 *
 * <p>Déclarée dans {@code AndroidManifest.xml} via
 * {@code android:name=".CovoitApp"}. Android instancie cette classe une seule
 * fois par processus, donc c'est le seul endroit correct pour configurer
 * Firestore : le faire dans une Activity rejouerait la configuration à chaque
 * rotation d'écran.
 *
 * <p>On n'y met rien d'autre. Une classe {@code Application} est tentante
 * comme fourre-tout global, mais tout ce qu'on y place rallonge le démarrage
 * de l'application, y compris quand l'utilisateur ne s'en sert pas.
 */
public class CovoitApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // Cache persistant : Firestore garde une copie locale des documents
        // déjà vus. Les LECTURES continuent donc de fonctionner hors ligne,
        // ce que le cahier des charges prévoit comme parade à une coupure
        // réseau pendant la soutenance.
        //
        // Attention à ne pas en déduire trop : une TRANSACTION, elle, exige le
        // réseau. Elle doit confronter les versions des documents au serveur,
        // ce qui est précisément ce qui empêche la surréservation. Réserver
        // hors ligne échouera donc, et doit afficher une erreur explicite
        // plutôt que de faire semblant d'avoir réussi.
        FirebaseFirestoreSettings parametres = new FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build();

        FirebaseFirestore.getInstance().setFirestoreSettings(parametres);
    }
}
