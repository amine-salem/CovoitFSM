package tn.fsm.covoitfsm.ui.reservations;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.data.model.Reservation;
import tn.fsm.covoitfsm.data.model.Trajet;

/**
 * Affiche les réservations d'un passager (F8).
 *
 * <p>Chaque ligne vient de deux documents, déjà recombinés par
 * {@link MesReservationsViewModel} : l'adaptateur ne fait que présenter.
 */
public class ReservationAdapter
        extends RecyclerView.Adapter<ReservationAdapter.Vue> {

    public interface SurClic {
        void surReservation(MesReservationsViewModel.Ligne ligne);
    }

    private static final Locale FR = Locale.FRENCH;

    private final List<MesReservationsViewModel.Ligne> lignes = new ArrayList<>();
    private final SurClic surClic;

    private final SimpleDateFormat formatDepart =
            new SimpleDateFormat("EEEE d MMMM 'à' HH:mm", FR);
    private final SimpleDateFormat formatReservation =
            new SimpleDateFormat("d MMMM yyyy", FR);

    public ReservationAdapter(SurClic surClic) {
        this.surClic = surClic;
    }

    public void remplacer(List<MesReservationsViewModel.Ligne> nouvelles) {
        lignes.clear();
        lignes.addAll(nouvelles);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vue onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vue(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reservation, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vue holder, int position) {
        holder.lier(lignes.get(position), formatDepart, formatReservation, surClic);
    }

    @Override
    public int getItemCount() {
        return lignes.size();
    }

    static class Vue extends RecyclerView.ViewHolder {

        private final TextView texteTrajet;
        private final TextView texteDate;
        private final TextView texteStatut;
        private final TextView texteReserveLe;

        Vue(@NonNull View itemView) {
            super(itemView);
            texteTrajet = itemView.findViewById(R.id.texteTrajet);
            texteDate = itemView.findViewById(R.id.texteDate);
            texteStatut = itemView.findViewById(R.id.texteStatut);
            texteReserveLe = itemView.findViewById(R.id.texteReserveLe);
        }

        void lier(MesReservationsViewModel.Ligne ligne,
                  SimpleDateFormat formatDepart,
                  SimpleDateFormat formatReservation,
                  SurClic surClic) {

            Reservation reservation = ligne.getReservation();
            Trajet trajet = ligne.getTrajet();

            // Tous les champs sont renseignés à chaque passage, y compris dans
            // les branches « rien à montrer » : un RecyclerView recycle ses
            // vues, et un champ laissé de côté garderait la valeur de la ligne
            // précédente.
            if (trajet == null) {
                texteTrajet.setText(R.string.reservation_trajet_inconnu);
                texteDate.setText("");
            } else {
                texteTrajet.setText(itemView.getContext().getString(
                        R.string.trajet_ligne,
                        trajet.getVilleDepart(), trajet.getVilleArrivee()));
                texteDate.setText(trajet.getDateHeure() == null
                        ? "" : formatDepart.format(trajet.getDateHeure()));
            }

            texteStatut.setText(statutAffiche(trajet, reservation));

            texteReserveLe.setText(reservation.getDateReservation() == null
                    ? ""
                    : itemView.getContext().getString(R.string.reservation_date,
                            formatReservation.format(reservation.getDateReservation())));

            itemView.setOnClickListener(v -> surClic.surReservation(ligne));
        }

        /**
         * Le trajet annulé prime sur la réservation.
         *
         * <p>Dans le cas normal la cascade (F9) annule les deux ensemble, donc
         * les deux statuts concordent. Mais une règle de sécurité ne sait pas
         * énumérer une collection : rien n'empêche un trajet annulé de laisser
         * une réservation « confirmée » derrière lui (décision D18). Afficher
         * alors « Réservation confirmée » serait un mensonge pour le passager,
         * qui irait attendre un trajet qui n'aura pas lieu.
         */
        private int statutAffiche(Trajet trajet, Reservation reservation) {
            if (trajet != null && trajet.estAnnule()) {
                return R.string.erreur_trajet_annule;
            }
            return reservation.estAnnulee()
                    ? R.string.reservation_statut_annulee
                    : R.string.reservation_statut_confirmee;
        }
    }
}
