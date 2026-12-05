package tn.fsm.covoitfsm.ui.common;

import androidx.annotation.StringRes;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.firestore.FirebaseFirestoreException;

import tn.fsm.covoitfsm.R;

/**
 * Traduit une exception Firebase en message français.
 *
 * <p>Extrait d'{@code AuthViewModel} au Milestone 4 : le profil avait besoin
 * des mêmes traductions, et dupliquer cette logique garantissait qu'un jour les
 * deux écrans diraient des choses différentes pour la même panne.
 *
 * <p><b>Pourquoi cette classe est ici et pas dans la couche données.</b> Elle
 * importe des types Firebase, ce qui ressemble à une entorse à la règle « l'UI
 * ignore Firebase ». La règle vise les <i>Activities</i>, et le compromis est
 * assumé : choisir un message destiné à l'utilisateur est une décision
 * d'interface, donc un repository n'a rien à faire avec {@code R.string}. Le
 * gain réel est que toute la connaissance des exceptions Firebase est
 * concentrée dans UN fichier, au lieu d'être dispersée dans chaque ViewModel.
 *
 * <p>Les messages du SDK sont en anglais et parlent d'implémentation
 * (« The password is invalid or the user does not have a password »). Les
 * afficher tels quels serait illisible pour un étudiant et contraire à
 * l'exigence d'interface en français.
 */
public final class TraducteurErreur {

    private TraducteurErreur() {
        // Classe utilitaire : jamais instanciée.
    }

    @StringRes
    public static int messagePour(Exception erreur) {
        if (erreur == null) {
            return R.string.erreur_inconnue;
        }
        if (erreur instanceof FirebaseAuthWeakPasswordException) {
            return R.string.erreur_mot_de_passe_court;
        }
        if (erreur instanceof FirebaseAuthUserCollisionException) {
            return R.string.erreur_email_deja_utilise;
        }
        // Firebase renvoie aussi cette exception pour un email inconnu, afin de
        // ne pas révéler quels comptes existent. Le message français reste donc
        // volontairement ambigu.
        if (erreur instanceof FirebaseAuthInvalidCredentialsException
                || erreur instanceof FirebaseAuthInvalidUserException) {
            return R.string.erreur_identifiants_invalides;
        }
        if (erreur instanceof FirebaseNetworkException) {
            return R.string.erreur_reseau;
        }
        if (erreur instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code code = ((FirebaseFirestoreException) erreur).getCode();
            if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return R.string.erreur_permission;
            }
            if (code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                return R.string.erreur_reseau;
            }
        }
        return R.string.erreur_inconnue;
    }
}
