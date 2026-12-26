// Forteresse — Copyright (C) 2026 DEZ245 — GPL-3.0-or-later
package ca.atelierdez.forteresse;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** L'écran plein qui se dresse devant l'app : le dessin du style (herse ou cage), puis le choix. */
class Porte {
    static final int CHOIX = 0, EPUISEE = 1, ECOULE = 2;

    interface Reponse {
        void ouvrir(boolean quandMeme);
        void partir(boolean renonce);
    }

    private final Context c;
    private final Reponse reponse;
    private final WindowManager wm;
    private final Handler horloge = new Handler(Looper.getMainLooper());
    private final Typeface police;
    private View racine;

    Porte(Context c, Reponse r) {
        this.c = c;
        reponse = r;
        wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        police = Typeface.createFromAsset(c.getAssets(), Dessin.POLICE);
    }

    boolean visible() { return racine != null; }

    void cacher() {
        horloge.removeCallbacksAndMessages(null);
        if (racine == null) return;
        View v = racine;
        racine = null;
        try { wm.removeView(v); } catch (IllegalArgumentException dejaPartie) { /* rien */ }
    }

    private int dp(float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    private TextView texte(LinearLayout l, String s, float sp, int couleur, int haut) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(couleur);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.2f);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(haut);
        l.addView(t, p);
        return t;
    }

    private Button bouton(LinearLayout l, String s, boolean plein) {
        Button b = new Button(c);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(17);
        b.setStateListAnimator(null);
        GradientDrawable f = new GradientDrawable();
        f.setCornerRadius(dp(6));
        if (plein) f.setColor(Dessin.ENCRE); else f.setStroke(dp(1), Dessin.PALE);
        b.setBackground(f);
        b.setTextColor(plein ? Dessin.FOND : Dessin.ENCRE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(54));
        p.topMargin = dp(12);
        l.addView(b, p);
        return b;
    }

    static String ouvertures(int n) { return n + (n > 1 ? " ouvertures" : " ouverture"); }

    void montrer(int mode, String nom, int restantes, int permises, final int minutes, int souffle, int retour) {
        cacher();
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setPadding(dp(28), dp(48), dp(28), dp(48));

        final Dessin dessin = new Dessin(c, permises, restantes);
        l.addView(dessin, new LinearLayout.LayoutParams(dp(Dessin.LARGEUR), dp(Dessin.HAUTEUR)));

        TextView titre = texte(l, nom, 40, Dessin.ENCRE, 24);
        titre.setTypeface(police);

        String gros, petit;
        if (mode == CHOIX) {
            gros = "Il te reste " + ouvertures(restantes) + " sur " + permises + " aujourd'hui.";
            petit = retour > 0 ? "Si tu sors, t'as " + retour + " min pour revenir finir ta séance."
                : "Si tu sors de l'app, la séance est finie.";
        } else if (mode == ECOULE) {
            gros = "Temps écoulé.";
            petit = "Tes " + minutes + " min sont faites. C'est toi qui décides.";
        } else {
            gros = permises == 0 ? "Tu as choisi zéro ouverture pour cette app."
                : permises == 1 ? "Tu as pris ton ouverture du jour."
                : "Tu as pris tes " + ouvertures(permises) + " du jour.";
            petit = "Tu peux passer quand même. Ce sera noté dans ton rapport.";
        }
        texte(l, gros, 20, Dessin.ENCRE, 14);
        texte(l, petit, 16, Dessin.PALE, 6);

        View espace = new View(c);
        l.addView(espace, new LinearLayout.LayoutParams(1, dp(20)));

        final boolean choix = mode == CHOIX, renonce = mode != ECOULE;
        bouton(l, choix ? "Pas maintenant" : renonce ? "Je tiens bon" : "J'arrête là", true).setOnClickListener(new View.OnClickListener() {
            private boolean fait;
            @Override public void onClick(View v) {
                if (fait) return;
                fait = true;
                horloge.removeCallbacksAndMessages(null);
                reponse.partir(renonce);
            }
        });
        final Button b = bouton(l, "", false);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                b.setEnabled(false);
                dessin.lever(new Runnable() {
                    @Override public void run() { if (visible()) reponse.ouvrir(!choix); }
                });
            }
        });
        attendre(b, souffle, (choix ? "Ouvrir pour " : mode == ECOULE ? "Continuer quand même " : "Y aller quand même ")
            + minutes + " min");

        ScrollView s = new ScrollView(c);
        s.setFillViewport(true);
        s.setBackgroundColor(Dessin.FOND);
        s.addView(l, new ViewGroup.LayoutParams(-1, -1));

        // Pas « focusable » : Retour et Accueil continuent de fonctionner normalement.
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, -1,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE);
        p.setTitle(Mots.NOM);
        try { // couvre aussi l'encoche (champ apparu avec Android 9)
            WindowManager.LayoutParams.class.getField("layoutInDisplayCutoutMode")
                .setInt(p, android.os.Build.VERSION.SDK_INT >= 30 ? 3 : 1);
        } catch (Exception vieilAndroid) { /* rien */ }
        try { // couvre aussi les barres du système (Android 11 et plus)
            WindowManager.LayoutParams.class.getMethod("setFitInsetsTypes", int.class).invoke(p, 0);
        } catch (Exception vieilAndroid) { /* rien */ }
        wm.addView(s, p);
        racine = s;
    }

    /** Le temps de souffler : le bouton Ouvrir se débloque après quelques secondes. */
    private void attendre(final Button b, final int s, final String fin) {
        b.setEnabled(s <= 0);
        b.setTextColor(s <= 0 ? Dessin.ENCRE : Dessin.PALE);
        b.setText(s <= 0 ? fin : "Encore " + s + " s pour y penser");
        if (s > 0) horloge.postDelayed(new Runnable() {
            @Override public void run() { attendre(b, s - 1, fin); }
        }, 1000);
    }
}
