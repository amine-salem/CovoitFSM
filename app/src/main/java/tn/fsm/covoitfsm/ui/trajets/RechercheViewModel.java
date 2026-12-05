package tn.fsm.covoitfsm.ui.trajets;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import java.util.Date;
import java.util.List;

import tn.fsm.covoitfsm.data.firestore.Reponse;
import tn.fsm.covoitfsm.data.model.Trajet;
import tn.fsm.covoitfsm.data.repository.TrajetRepository;
import tn.fsm.covoitfsm.ui.common.Resource;
import tn.fsm.covoitfsm.ui.common.TraducteurErreur;

/**
 * État de l'écran de recherche (F4).
 *
 * <p>Les filtres sont eux-mêmes un {@code LiveData}. Quand ils changent,
 * {@link Transformations#switchMap} abandonne la requête précédente et en
 * observe une nouvelle — ce qui retire aussi son listener Firestore. Sans cela,
 * chaque recherche laisserait derrière elle une écoute active : au bout de dix
 * recherches, dix listeners continueraient de recevoir des mises à jour pour
 * des résultats que plus personne n'affiche.
 */
public class RechercheViewModel extends ViewModel {

    /** Jeu de filtres courant. Immuable : on en publie un nouveau à chaque recherche. */
    private static final class Filtres {
        @Nullable final String villeDepart;
        @Nullable final String villeArrivee;
        @Nullable final Date jour;

        Filtres(@Nullable String villeDepart, @Nullable String villeArrivee, @Nullable Date jour) {
            this.villeDepart = villeDepart;
            this.villeArrivee = villeArrivee;
            this.jour = jour;
        }
    }

    private final MutableLiveData<Filtres> filtres = new MutableLiveData<>();
    private final MutableLiveData<Long> jourChoisi = new MutableLiveData<>();
    private final LiveData<Resource<List<Trajet>>> resultats;

    public RechercheViewModel() {
        this(new TrajetRepository());
    }

    RechercheViewModel(TrajetRepository trajetRepository) {
        resultats = Transformations.switchMap(filtres, f ->
                Transformations.map(
                        trajetRepository.rechercher(f.villeDepart, f.villeArrivee, f.jour),
                        this::convertir));

        // Valeur initiale explicite, même nulle. Un LiveData sans valeur ne
        // notifie jamais ses observateurs : le bouton de filtre par date
        // restait vide, parce que le code qui écrit son libellé n'avait
        // jamais été appelé.
        jourChoisi.setValue(null);

        // Recherche initiale sans filtre : l'écran s'ouvre sur tous les
        // trajets à venir plutôt que sur un formulaire vide.
        filtres.setValue(new Filtres(null, null, null));
    }

    public LiveData<Resource<List<Trajet>>> getResultats() {
        return resultats;
    }

    /** Jour filtré, ou {@code null} pour « toutes les dates ». */
    public LiveData<Long> getJourChoisi() {
        return jourChoisi;
    }

    public void choisirJour(@Nullable Long millisecondes) {
        jourChoisi.setValue(millisecondes);
    }

    public void rechercher(@Nullable String villeDepart, @Nullable String villeArrivee) {
        Long jour = jourChoisi.getValue();
        filtres.setValue(new Filtres(villeDepart, villeArrivee,
                jour == null ? null : new Date(jour)));
    }

    /**
     * Traduit la réponse de la couche données en état d'écran.
     *
     * <p>Une liste vide reste un SUCCÈS : {@code Resource.estVide()} permettra
     * à l'écran de dire « aucun trajet trouvé » au lieu d'afficher une erreur.
     * Une recherche sans résultat a parfaitement fonctionné.
     */
    private Resource<List<Trajet>> convertir(Reponse<List<Trajet>> reponse) {
        if (reponse.estErreur()) {
            return Resource.erreur(TraducteurErreur.messagePour(reponse.getErreur()),
                    reponse.getErreur() == null ? null : reponse.getErreur().getMessage());
        }
        List<Trajet> donnees = reponse.getDonnees();
        return Resource.succes(donnees);
    }
}
