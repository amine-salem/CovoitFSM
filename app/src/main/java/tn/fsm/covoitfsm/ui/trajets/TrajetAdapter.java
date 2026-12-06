package tn.fsm.covoitfsm.ui.trajets;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.data.model.Trajet;

/**
 * Affiche une liste de trajets dans un {@link RecyclerView}.
 *
 * <p>Un {@code RecyclerView} ne crée qu'une poignée de vues et les RECYCLE au
 * défilement, au lieu d'en fabriquer une par élément. C'est ce qui permet
 * d'afficher une longue liste sans saturer la mémoire — et c'est aussi le
 * piège classique : comme une vue est réutilisée, {@link #onBindViewHolder}
 * doit renseigner <b>tous</b> les champs à chaque fois. Un champ laissé de
 * côté garderait la valeur du trajet précédent.
 */
public class TrajetAdapter extends RecyclerView.Adapter<TrajetAdapter.Vue> {

    /** Ce que l'écran fait quand on touche un trajet. */
    public interface SurClic {
        void surTrajet(Trajet trajet);
    }

    private static final Locale FR = Locale.FRENCH;

    private final List<Trajet> trajets = new ArrayList<>();
    private final SurClic surClic;

    private final SimpleDateFormat formatDate = new SimpleDateFormat("EEEE d MMMM 'à' HH:mm", FR);

    public TrajetAdapter(SurClic surClic) {
        this.surClic = surClic;
    }

    public void remplacer(List<Trajet> nouveaux) {
        trajets.clear();
        trajets.addAll(nouveaux);
        // notifyDataSetChanged suffit ici : la liste vient d'une requête qui
        // renvoie son résultat entier. DiffUtil deviendrait utile si on
        // appliquait des deltas, ce qui n'est pas le cas.
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vue onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vue = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_trajet, parent, false);
        return new Vue(vue);
    }

    @Override
    public void onBindViewHolder(@NonNull Vue holder, int position) {
        Trajet trajet = trajets.get(position);
        holder.lier(trajet, formatDate, surClic);
    }

    @Override
    public int getItemCount() {
        return trajets.size();
    }

    static class Vue extends RecyclerView.ViewHolder {

        private final TextView texteTrajet;
        private final TextView texteDate;
        private final TextView textePlacesPrix;
        private final TextView texteStatut;

        Vue(@NonNull View itemView) {
            super(itemView);
            texteTrajet = itemView.findViewById(R.id.texteTrajet);
            texteDate = itemView.findViewById(R.id.texteDate);
            textePlacesPrix = itemView.findViewById(R.id.textePlacesPrix);
            texteStatut = itemView.findViewById(R.id.texteStatut);
        }

        void lier(Trajet trajet, SimpleDateFormat formatDate, SurClic surClic) {
            texteTrajet.setText(itemView.getContext().getString(
                    R.string.trajet_ligne, trajet.getVilleDepart(), trajet.getVilleArrivee()));

            texteDate.setText(trajet.getDateHeure() == null
                    ? "" : formatDate.format(trajet.getDateHeure()));

            textePlacesPrix.setText(itemView.getContext().getResources().getQuantityString(
                    R.plurals.trajet_places_restantes,
                    trajet.getPlacesRestantes(),
                    trajet.getPlacesRestantes(),
                    trajet.getPrixParPlace()));

            afficherStatut(trajet);

            itemView.setOnClickListener(v -> surClic.surTrajet(trajet));
        }

        /**
         * Montre « Annulé » ou « Trajet passé », et rien dans le cas normal.
         *
         * <p>Les deux branches sont renseignées explicitement, y compris celle
         * qui cache la vue. Un {@code RecyclerView} RECYCLE ses vues : un
         * {@code setVisibility(GONE)} oublié laisserait le trajet suivant
         * porter le statut du précédent. C'est le piège classique de
         * {@code onBindViewHolder}, et il ne se voit qu'au défilement.
         */
        private void afficherStatut(Trajet trajet) {
            if (trajet.estAnnule()) {
                texteStatut.setText(R.string.trajet_statut_annule);
                texteStatut.setVisibility(View.VISIBLE);
                return;
            }
            if (trajet.estTermine(new Date())) {
                texteStatut.setText(R.string.trajet_statut_passe);
                texteStatut.setVisibility(View.VISIBLE);
                return;
            }
            texteStatut.setVisibility(View.GONE);
        }
    }
}
