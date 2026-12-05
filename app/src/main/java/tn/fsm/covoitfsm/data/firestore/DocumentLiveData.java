package tn.fsm.covoitfsm.data.firestore;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.ListenerRegistration;

/**
 * Un document Firestore observé en temps réel, exposé comme {@link LiveData}.
 *
 * <p>C'est la pièce centrale décrite dans ARCHITECTURE.md section 6, et elle
 * existe pour résoudre structurellement deux bugs classiques plutôt que par
 * discipline :
 *
 * <ol>
 *   <li><b>Fuite de listener.</b> {@code addSnapshotListener} garde une
 *       référence vivante jusqu'à ce qu'on appelle {@code remove()}. Oublier ce
 *       retrait maintient l'écran entier en mémoire et continue de consommer du
 *       réseau. Ici l'enregistrement a lieu dans {@link #onActive()} et le
 *       retrait dans {@link #onInactive()} : on ne peut pas oublier, puisqu'on
 *       ne le fait jamais à la main.</li>
 *   <li><b>Livraison à une vue morte.</b> {@code LiveData} ne notifie pas un
 *       observateur dont le cycle de vie est arrêté, donc aucun callback
 *       n'arrive sur une Activity détruite.</li>
 * </ol>
 *
 * <p>Quand l'écran devient visible, {@code onActive()} est appelé ; quand il
 * passe en arrière-plan, {@code onInactive()}. Le listener vit donc exactement
 * aussi longtemps que l'écran qui l'observe.
 *
 * <p>Note sur le cache : Firestore livre d'abord la version locale puis la
 * version serveur. L'écran peut donc être peint deux fois, et c'est voulu —
 * l'utilisateur voit ses données immédiatement, même hors connexion.
 *
 * @param <T> le type du modèle, construit par le mapping automatique Firestore
 */
public class DocumentLiveData<T> extends LiveData<Reponse<T>> {

    private static final String TAG = "CovoitFSM";

    private final DocumentReference reference;
    private final Class<T> type;

    private ListenerRegistration enregistrement;

    public DocumentLiveData(@NonNull DocumentReference reference, @NonNull Class<T> type) {
        this.reference = reference;
        this.type = type;
    }

    @Override
    protected void onActive() {
        enregistrement = reference.addSnapshotListener((instantane, erreur) -> {
            if (erreur != null) {
                Log.w(TAG, "Ecoute Firestore en echec: " + reference.getPath(), erreur);
                setValue(Reponse.erreur(erreur));
                return;
            }
            if (instantane == null || !instantane.exists()) {
                // Pas une erreur : le document n'existe simplement pas.
                setValue(Reponse.absent());
                return;
            }
            T objet = instantane.toObject(type);
            setValue(objet == null ? Reponse.absent() : Reponse.present(objet));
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
