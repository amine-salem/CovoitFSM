package tn.fsm.covoitfsm.ui.common;

import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Applique les marges des barres système au contenu d'un écran.
 *
 * <p><b>Pourquoi c'est nécessaire.</b> Depuis Android 15, une application qui
 * cible un SDK récent est dessinée « bord à bord » : sa fenêtre occupe tout
 * l'écran, barre d'état et barre de navigation comprises. Sans traitement, le
 * haut du contenu se retrouve DERRIÈRE ces barres. Le symptôme est trompeur —
 * la mise en page semble correcte, mais les premiers éléments sont
 * invisibles, et on soupçonne d'abord le layout.
 *
 * <p>C'est exactement ce qui est arrivé à l'écran de recherche : la barre de
 * filtres était cachée derrière la barre d'outils, et le bouton « Rechercher »
 * apparaissait coupé en deux. L'écran de profil souffrait du même défaut sans
 * qu'on le voie, parce que son titre interne, masqué lui aussi, faisait
 * doublon avec celui de la barre d'outils.
 *
 * <p>On lit les marges au lieu de les coder en dur : elles varient selon
 * l'appareil, l'orientation, l'encoche, et la navigation par gestes ou par
 * boutons.
 */
public final class Bords {

    private Bords() {
        // Classe utilitaire : jamais instanciée.
    }

    /**
     * Ajoute au-dessus et en dessous de {@code vue} la place occupée par les
     * barres système, en conservant les marges intérieures déjà définies dans
     * le layout.
     */
    public static void appliquer(View vue) {
        final int gauche = vue.getPaddingLeft();
        final int haut = vue.getPaddingTop();
        final int droite = vue.getPaddingRight();
        final int bas = vue.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(vue, (v, fenetre) -> {
            Insets barres = fenetre.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(gauche + barres.left,
                    haut + barres.top,
                    droite + barres.right,
                    bas + barres.bottom);
            return fenetre;
        });
    }
}
