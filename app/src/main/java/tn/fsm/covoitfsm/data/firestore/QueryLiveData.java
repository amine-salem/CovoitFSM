package tn.fsm.covoitfsm.data.firestore;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

/**
 * Le résultat d'une requête Firestore, observé en temps réel.
 *
 * <p>Même mécanisme que {@link DocumentLiveData}, appliqué à une collection :
 * le listener est enregistré dans {@code onActive()} et retiré dans
 * {@code onInactive()}, donc il vit exactement aussi longtemps que l'écran qui
 * l'observe.
 *
 * <p>L'intérêt du temps réel est direct ici : quand un passager réservera
 * (Milestone 7), la liste affichée chez les autres se mettra à jour toute
 * seule. Personne n'aura à tirer pour rafraîchir, et personne ne verra une
 * place qui n'existe plus.
 *
 * <p>Une liste vide n'est pas une erreur : c'est {@link Reponse#present(Object)}
 * avec zéro élément, que l'écran traduira par « aucun trajet trouvé ». Une
 * recherche sans résultat a parfaitement fonctionné.
 *
 * @param <T> le type du modèle
 */
public class QueryLiveData<T> extends LiveData<Reponse<List<T>>> {

    private static final String TAG = "CovoitFSM";

    private final Query requete;
    private final Class<T> type;

    private ListenerRegistration enregistrement;

    public QueryLiveData(@NonNull Query requete, @NonNull Class<T> type) {
        this.requete = requete;
        this.type = type;
    }

    @Override
    protected void onActive() {
        enregistrement = requete.addSnapshotListener((instantane, erreur) -> {
            if (erreur != null) {
                // Cause la plus fréquente ici : index composite manquant.
                // Firestore le dit explicitement et fournit même un lien de
                // création dans le message.
                Log.w(TAG, "Requete Firestore en echec", erreur);
                setValue(Reponse.erreur(erreur));
                return;
            }
            if (instantane == null) {
                setValue(Reponse.present(new ArrayList<>()));
                return;
            }
            List<T> resultats = new ArrayList<>(instantane.size());
            for (DocumentSnapshot document : instantane.getDocuments()) {
                T objet = document.toObject(type);
                if (objet != null) {
                    resultats.add(objet);
                }
            }
            setValue(Reponse.present(resultats));
        });
    }

    @Override
    protected void onInactive() {
        if (enregistrement != null) {
            enregistrement.remove();
            enregistrement = null;
        }
    }
}
