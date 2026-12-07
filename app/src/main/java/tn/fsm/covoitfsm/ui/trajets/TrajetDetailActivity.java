package tn.fsm.covoitfsm.ui.trajets;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import tn.fsm.covoitfsm.R;
import tn.fsm.covoitfsm.data.firestore.Reponse;
import tn.fsm.covoitfsm.data.model.ContactTrajet;
import tn.fsm.covoitfsm.data.model.Reservation;
import tn.fsm.covoitfsm.data.model.Trajet;
import tn.fsm.covoitfsm.data.model.Utilisateur;
import tn.fsm.covoitfsm.ui.common.Resource;
import tn.fsm.covoitfsm.util.Telephone;

/**
 * Détail d'un trajet (F5), réservation (F6), annulation (F7) et contact du
 * conducteur (F10).
 */
public class TrajetDetailActivity extends AppCompatActivity {

    public static final String EXTRA_TRAJET_ID = "trajetId";

    private static final String TAG = "CovoitFSM";

    private static final Locale FR = Locale.FRENCH;

    private TrajetDetailViewModel viewModel;

    private TextView texteTrajet;
    private TextView texteDate;
    private TextView textePlaces;
    private TextView textePrix;
    private TextView textePointRencontre;
    private TextView texteConducteur;
    private TextView texteTelephone;
    private TextView texteStatutReservation;
    private Button boutonAction;
    private ProgressBar progression;
    private TextView texteErreur;

    /**
     * Le bloc réservé au conducteur. Déclaré en {@link View} et non en
     * {@code LinearLayout} : dans le layout, l'identifiant est porté par la
     * carte qui enveloppe le bloc, pour que le masquer masque aussi son
     * contour. Une MaterialCardView est un FrameLayout, donc la conversion
     * échouerait au démarrage. Ce champ ne reçoit que des setVisibility.
     */
    private View blocConducteur;
    private TextView texteNombrePassagers;
    private LinearLayout listePassagers;
    private Button boutonAnnulerTrajet;

    @Nullable private Trajet trajetCourant;
    private boolean jaiReserve;

    /** Le numéro du conducteur, prêt pour le composeur, ou null (F10). */
    @Nullable private String telephoneConducteur;

    private final SimpleDateFormat formatDate =
            new SimpleDateFormat("EEEE d MMMM yyyy 'à' HH:mm", FR);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trajet_detail);
        tn.fsm.covoitfsm.ui.common.Bords.appliquer(findViewById(R.id.racine));
        setTitle(R.string.titre_detail);

        texteTrajet = findViewById(R.id.texteTrajet);
        texteDate = findViewById(R.id.texteDate);
        textePlaces = findViewById(R.id.textePlaces);
        textePrix = findViewById(R.id.textePrix);
        textePointRencontre = findViewById(R.id.textePointRencontre);
        texteConducteur = findViewById(R.id.texteConducteur);
        texteTelephone = findViewById(R.id.texteTelephone);
        texteStatutReservation = findViewById(R.id.texteStatutReservation);
        boutonAction = findViewById(R.id.boutonAction);
        progression = findViewById(R.id.progression);
        texteErreur = findViewById(R.id.texteErreur);

        blocConducteur = findViewById(R.id.blocConducteur);
        texteNombrePassagers = findViewById(R.id.texteNombrePassagers);
        listePassagers = findViewById(R.id.listePassagers);
        boutonAnnulerTrajet = findViewById(R.id.boutonAnnulerTrajet);

        viewModel = new ViewModelProvider(this).get(TrajetDetailViewModel.class);

        String trajetId = getIntent().getStringExtra(EXTRA_TRAJET_ID);
        if (trajetId == null) {
            afficherErreur(R.string.erreur_trajet_introuvable);
            return;
        }
        viewModel.initialiser(trajetId);

        boutonAction.setOnClickListener(v -> {
            if (jaiReserve) {
                viewModel.annuler();
            } else {
                viewModel.reserver();
            }
        });

        boutonAnnulerTrajet.setOnClickListener(v -> confirmerAnnulationTrajet());

        viewModel.getTrajet().observe(this, this::afficherTrajet);
        viewModel.getPassagers().observe(this, this::afficherPassagers);
        viewModel.getEtatAnnulationTrajet().observe(this, this::afficherAnnulationTrajet);
        viewModel.getConducteur().observe(this, this::afficherConducteur);
        viewModel.getMaReservation().observe(this, this::afficherMaReservation);
        viewModel.getContactConducteur().observe(this, this::surContactConducteur);
        viewModel.getEtatAction().observe(this, this::afficherAction);
    }

    private void afficherTrajet(Resource<Trajet> etat) {
        progression.setVisibility(etat.estChargement() ? View.VISIBLE : View.GONE);

        if (etat.estErreur()) {
            afficherErreur(etat.getMessageErreur());
            return;
        }
        if (!etat.estSucces() || etat.getDonnees() == null) {
            return;
        }

        texteErreur.setVisibility(View.GONE);
        trajetCourant = etat.getDonnees();

        texteTrajet.setText(getString(R.string.trajet_ligne,
                trajetCourant.getVilleDepart(), trajetCourant.getVilleArrivee()));
        texteDate.setText(trajetCourant.getDateHeure() == null
                ? "" : formatDate.format(trajetCourant.getDateHeure()));
        // Ce compteur descend en direct quand un autre passager réserve :
        // c'est le listener temps réel, pas un rafraîchissement manuel.
        textePlaces.setText(getResources().getQuantityString(
                R.plurals.detail_places_restantes,
                trajetCourant.getPlacesRestantes(),
                trajetCourant.getPlacesRestantes(),
                trajetCourant.getPlacesTotal()));
        textePrix.setText(getString(R.string.detail_prix, trajetCourant.getPrixParPlace()));
        textePointRencontre.setText(getString(R.string.detail_point_rencontre,
                trajetCourant.getPointRencontre()));

        majAction();
    }

    private void afficherConducteur(Resource<Utilisateur> etat) {
        if (etat.estSucces() && etat.getDonnees() != null) {
            texteConducteur.setText(getString(R.string.detail_conducteur,
                    etat.getDonnees().getNom()));
        }
    }

    private void afficherMaReservation(Reponse<Reservation> reponse) {
        Reservation r = reponse.getDonnees();
        jaiReserve = reponse.estPresent() && r != null && r.estConfirmee();
        majAction();
    }

    /**
     * Le téléphone du conducteur (F10), qui n'arrive que si la réservation est
     * confirmée — le ViewModel n'écoute pas ce document autrement.
     */
    private void surContactConducteur(Reponse<ContactTrajet> reponse) {
        if (reponse.estErreur()) {
            // Un refus arrive normalement UNE fois : juste après une
            // annulation. La règle retire l'accès dès que le statut passe à
            // « annulée » (D21), et l'écouteur Firestore est encore en place
            // l'instant d'après : il reçoit donc un PERMISSION_DENIED avant
            // d'être retiré. Observé au Milestone 10, sans conséquence —
            // l'écran remet la phrase masquée, puisque les données sont nulles.
            //
            // Un refus DURABLE, lui, voudrait dire que la règle et l'écran ne
            // sont plus d'accord sur qui a le droit de lire. C'est pour celui-là
            // que la trace reste.
            Log.w(TAG, "Contact du conducteur non lisible (attendu juste apres une annulation)",
                    reponse.getErreur());
        }
        ContactTrajet contact = reponse.getDonnees();
        telephoneConducteur = contact == null
                ? null : Telephone.numeroAppelable(contact.getTelephoneConducteur());
        majAction();
    }

    /**
     * Décide ce que le bouton propose, à partir de l'état réel.
     *
     * <p>Un seul endroit décide, à partir du trajet ET de la réservation. Les
     * laisser se peindre séparément produirait des états incohérents — par
     * exemple « Réserver » encore actif sur un trajet devenu complet.
     */
    private void majAction() {
        if (trajetCourant == null) {
            return;
        }

        if (viewModel.estMonTrajet(trajetCourant)) {
            texteStatutReservation.setText(trajetCourant.estAnnule()
                    ? R.string.trajet_statut_annule : R.string.detail_votre_trajet);
            texteStatutReservation.setVisibility(View.VISIBLE);
            boutonAction.setVisibility(View.GONE);
            // Le conducteur n'a pas besoin de son propre numéro : il voit celui
            // de chacun de ses passagers, plus bas.
            masquerTelephone();
            texteTelephone.setVisibility(View.GONE);

            // Les passagers et l'annulation n'existent que pour le conducteur.
            blocConducteur.setVisibility(View.VISIBLE);
            boutonAnnulerTrajet.setVisibility(
                    trajetCourant.estAnnulable(new Date()) ? View.VISIBLE : View.GONE);
            return;
        }

        // Et surtout : remis à GONE pour tout autre visiteur. Sans cette
        // ligne, un passager qui ouvre un trajet après avoir consulté le sien
        // verrait le bloc rester affiché — la vue est réutilisée, pas
        // reconstruite.
        blocConducteur.setVisibility(View.GONE);

        if (jaiReserve) {
            texteStatutReservation.setText(R.string.detail_vous_avez_reserve);
            texteStatutReservation.setVisibility(View.VISIBLE);
            boutonAction.setText(R.string.action_annuler_reservation);
            boutonAction.setVisibility(View.VISIBLE);
            boutonAction.setEnabled(true);
            // Le numéro devient lisible : la règle de sécurité l'autorise dès
            // que la réservation est confirmée (D7, D21).
            afficherTelephoneConducteur();
            return;
        }

        masquerTelephone();
        texteTelephone.setVisibility(View.VISIBLE);
        boolean reservable = trajetCourant.estReservable(new Date());
        boutonAction.setText(R.string.action_reserver);
        boutonAction.setVisibility(View.VISIBLE);
        boutonAction.setEnabled(reservable);

        if (!reservable) {
            texteStatutReservation.setText(trajetCourant.getPlacesRestantes() <= 0
                    ? R.string.detail_complet : R.string.erreur_trajet_termine);
            texteStatutReservation.setVisibility(View.VISIBLE);
        } else {
            texteStatutReservation.setVisibility(View.GONE);
        }
    }

    private void afficherAction(Resource<Boolean> etat) {
        boolean enCours = etat.estChargement();
        progression.setVisibility(enCours ? View.VISIBLE : View.GONE);
        boutonAction.setEnabled(!enCours);

        if (etat.estErreur()) {
            texteErreur.setText(etat.getMessageErreur());
            texteErreur.setVisibility(View.VISIBLE);
            majAction();
            return;
        }
        if (etat.estSucces()) {
            texteErreur.setVisibility(View.GONE);
            Toast.makeText(this,
                    Boolean.TRUE.equals(etat.getDonnees())
                            ? R.string.reservation_confirmee : R.string.reservation_annulee,
                    Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Remplit la liste des passagers (F8) : nom et téléphone.
     *
     * <p>Le téléphone vient du document de réservation, pas du profil du
     * passager. C'est la décision D7 à l'œuvre : chacun recopie son propre
     * numéro à la réservation, et ce document n'est lisible que par ce
     * passager et par le conducteur du trajet. L'exigence « téléphone visible
     * seulement après réservation » tient donc par les règles, pas par un
     * masquage d'interface.
     */
    private void afficherPassagers(Resource<List<TrajetDetailViewModel.Passager>> etat) {
        // Vidé à chaque passage, puis reconstruit. Ajouter sans vider
        // dupliquerait toute la liste au moindre changement temps réel.
        listePassagers.removeAllViews();

        if (!etat.estSucces() || etat.getDonnees() == null) {
            return;
        }

        List<TrajetDetailViewModel.Passager> liste = etat.getDonnees();

        if (liste.isEmpty()) {
            // Le compteur est masqué, pas mis à zéro : « Aucun passager pour
            // le moment » dit déjà tout, et le doubler d'un « 0 passager »
            // serait du bruit.
            //
            // Cela évite aussi un faux pas visible : Android choisit la forme
            // du pluriel selon la langue de L'APPAREIL, pas celle des
            // chaînes. Sur un téléphone en anglais, zéro prend la forme
            // « other » et l'interface française affiche « 0 passagers ».
            texteNombrePassagers.setVisibility(View.GONE);
            listePassagers.addView(ligneTexte(getString(R.string.detail_aucun_passager)));
            return;
        }

        texteNombrePassagers.setVisibility(View.VISIBLE);
        texteNombrePassagers.setText(getResources().getQuantityString(
                R.plurals.detail_nombre_passagers, liste.size(), liste.size()));

        for (TrajetDetailViewModel.Passager passager : liste) {
            listePassagers.addView(lignePassager(
                    passager.getNom(),
                    passager.getReservation().getTelephonePassager()));
        }
    }

    /**
     * Une ligne de passager, cliquable quand son numéro est appelable (F10).
     *
     * <p>F10 demande d'appeler « le conducteur <b>ou le passager</b> » : c'est
     * ici la moitié conducteur. Le numéro du passager vient de
     * {@code telephonePassager}, que le passager a lui-même recopié dans sa
     * réservation (D7) — le conducteur du trajet est l'un des deux seuls
     * autorisés à le lire.
     *
     * <p>Sans numéro exploitable, la ligne reste du texte : un tap qui ne fait
     * rien se lit comme une panne.
     *
     * <p><b>Pourquoi aucun équivalent de {@link #rendreTelephoneInerte()}
     * ici.</b> {@code texteTelephone} est une vue unique du layout, réutilisée
     * à chaque changement d'état, donc un {@code OnClickListener} oublié y
     * survivrait à la perte des droits. Cette liste-ci est <b>vidée et
     * reconstruite</b> à chaque émission : les vues sont neuves, et aucun
     * listener ne peut survivre à un passager qui disparaît.
     */
    private TextView lignePassager(@Nullable String nom, @Nullable String telephone) {
        String affiche = nom == null ? getString(R.string.chargement) : nom;
        final String numero = Telephone.numeroAppelable(telephone);

        if (numero == null) {
            return ligneTexte(getString(R.string.passager_ligne, affiche,
                    telephone == null ? "" : telephone));
        }

        TextView vue = ligneTexte(getString(R.string.passager_ligne_appel, affiche, numero));
        vue.setOnClickListener(v -> ouvrirComposeur(numero));
        vue.setClickable(true);
        return vue;
    }

    /**
     * Une ligne de texte ajoutée par le code, au même format que les autres.
     *
     * <p>La ligne est <b>gonflée depuis {@code item_passager.xml}</b> et non
     * construite à la main : taille, couleur, hauteur minimale et marge vivent
     * ainsi dans les ressources, avec le reste de l'interface. Gonfler en
     * passant {@code listePassagers} comme parent sans l'y rattacher est ce
     * qui permet au {@code layout_marginTop} du fichier d'être respecté — sans
     * quoi il faudrait recalculer la marge en pixels à la main.
     */
    private TextView ligneTexte(String texte) {
        TextView vue = (TextView) getLayoutInflater()
                .inflate(R.layout.item_passager, listePassagers, false);
        vue.setText(texte);
        return vue;
    }

    /**
     * Demande confirmation avant d'annuler le trajet (F9).
     *
     * <p>La confirmation n'est pas une politesse : les règles de sécurité
     * refusent le retour de « annulé » à « actif », donc l'action est
     * réellement définitive, et elle annule aussi les réservations des
     * passagers. Un appui accidentel sur un bouton pleine largeur ne doit pas
     * pouvoir faire cela.
     */
    private void confirmerAnnulationTrajet() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialogue_annuler_titre)
                .setMessage(R.string.dialogue_annuler_message)
                .setPositiveButton(R.string.dialogue_annuler_confirmer,
                        (dialogue, bouton) -> viewModel.annulerTrajet())
                .setNegativeButton(R.string.dialogue_annuler_retour, null)
                .show();
    }

    private void afficherAnnulationTrajet(Resource<Boolean> etat) {
        boolean enCours = etat.estChargement();
        progression.setVisibility(enCours ? View.VISIBLE : View.GONE);
        boutonAnnulerTrajet.setEnabled(!enCours);

        if (etat.estErreur()) {
            texteErreur.setText(etat.getMessageErreur());
            texteErreur.setVisibility(View.VISIBLE);
            return;
        }
        if (etat.estSucces()) {
            texteErreur.setVisibility(View.GONE);
            Toast.makeText(this, R.string.trajet_annule_ok, Toast.LENGTH_SHORT).show();
            // Pas de finish() : le trajet est observé en temps réel, donc
            // l'écran se met à jour tout seul et montre « Annulé ». Le
            // conducteur voit le résultat de son action au lieu d'être
            // renvoyé en arrière sans confirmation visible.
        }
    }

    // ------------------------------------------------------- téléphone (F10)

    /**
     * Affiche le numéro du conducteur et rend la ligne cliquable.
     *
     * <p>Tant que le document de contact n'est pas arrivé, on affiche
     * « Chargement… » et <b>rien n'est cliquable</b> : un tap qui ne fait rien
     * se lit comme une panne.
     */
    private void afficherTelephoneConducteur() {
        texteTelephone.setVisibility(View.VISIBLE);

        final String numero = telephoneConducteur;
        if (numero == null) {
            texteTelephone.setText(R.string.chargement);
            rendreTelephoneInerte();
            return;
        }

        texteTelephone.setText(getString(R.string.detail_telephone_conducteur, numero));
        texteTelephone.setOnClickListener(v -> ouvrirComposeur(numero));
        texteTelephone.setClickable(true);
    }

    /** La phrase d'attente : le numéro ne sera visible qu'après réservation. */
    private void masquerTelephone() {
        texteTelephone.setText(R.string.detail_telephone_masque);
        rendreTelephoneInerte();
    }

    /**
     * Reposer le texte ne suffit pas : un {@code OnClickListener} laissé en
     * place reste collé à la vue. Comme {@code majAction()} est rappelée à
     * chaque changement d'état, un listener oublié composerait un numéro
     * auquel l'utilisateur n'a plus droit. Toutes les branches passent donc
     * ici.
     */
    private void rendreTelephoneInerte() {
        texteTelephone.setOnClickListener(null);
        texteTelephone.setClickable(false);
    }

    /**
     * Ouvre le composeur téléphonique, numéro prérempli (F10).
     *
     * <p>{@code ACTION_DIAL} et non {@code ACTION_CALL} : DIAL ouvre le
     * composeur et laisse l'utilisateur décider, sans aucune permission.
     * {@code ACTION_CALL} appellerait directement et exigerait la permission
     * {@code CALL_PHONE} — que le cahier des charges ne demande pas, et qu'il
     * faudrait alors justifier à l'installation.
     */
    private void ouvrirComposeur(String numero) {
        // Uri.fromParts et non Uri.parse("tel:" + numero) : fromParts encode
        // la partie opaque de l'URI, donc un indicatif « + » y survit.
        Intent intention = new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", numero, null));
        try {
            startActivity(intention);
        } catch (ActivityNotFoundException e) {
            // On ne demande PAS resolveActivity() d'abord : depuis Android 11,
            // la visibilité des paquets le fait renvoyer null sans déclaration
            // <queries> dans le manifeste, et on conclurait à tort qu'aucun
            // composeur n'existe. Tenter puis rattraper dit la vérité.
            Log.w(TAG, "Aucune activite pour ACTION_DIAL", e);
            Toast.makeText(this, R.string.erreur_pas_de_composeur, Toast.LENGTH_LONG).show();
        }
    }

    private void afficherErreur(int message) {
        progression.setVisibility(View.GONE);
        rendreTelephoneInerte();
        texteTelephone.setVisibility(View.GONE);
        boutonAction.setVisibility(View.GONE);
        // Le bloc du conducteur aussi : proposer d'annuler un trajet qu'on
        // n'a pas réussi à lire n'aurait aucun sens.
        blocConducteur.setVisibility(View.GONE);
        texteErreur.setText(message);
        texteErreur.setVisibility(View.VISIBLE);
    }
}
