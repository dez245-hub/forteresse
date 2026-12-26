// Forteresse — Copyright (C) 2026 DEZ245 — GPL-3.0-or-later
package ca.atelierdez.forteresse;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.view.View;

/**
 * La cage : un barreau par ouverture permise. Ceux qui restent passent devant l'oiseau, à l'encre;
 * les autres pâlissent derrière lui. Quand on ouvre, la cage se lève et l'oiseau s'envole.
 */
public class Dessin extends View {
    static final int FOND = Color.rgb(239, 231, 210), ENCRE = Color.rgb(47, 53, 43), PALE = Color.rgb(96, 95, 78);
    static final boolean CLAIR = true;
    static final String POLICE = "IMFELLDoublePica-Regular.ttf";
    static final int LARGEUR = 230, HAUTEUR = 260; // dp
    private static final int FANTOME = Color.rgb(201, 191, 165), BOIS = Color.rgb(138, 106, 69);

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path c = new Path();
    private final Drawable oiseau, feuillage;
    private final int permises, restantes;
    private float levee;

    Dessin(Context x, int permises, int restantes) {
        super(x);
        this.permises = permises;
        this.restantes = restantes;
        oiseau = x.getDrawable(R.drawable.oiseau);
        oiseau.setBounds(0, 0, 84, 78);
        feuillage = x.getDrawable(R.drawable.feuillage);
        feuillage.setBounds(0, 0, 110, 138);
    }

    public void setLevee(float v) { levee = v; invalidate(); }
    public float getLevee() { return levee; }

    void lever(final Runnable apres) {
        ObjectAnimator a = ObjectAnimator.ofFloat(this, "levee", 0f, 1f);
        a.setDuration(850);
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator x) { apres.run(); }
        });
        a.start();
    }

    private void trait(Canvas k, float epais, int couleur) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(epais);
        p.setColor(couleur);
        k.drawPath(c, p);
    }

    private void barreaux(Canvas k, boolean restants) {
        int n = permises < 1 || permises > 14 ? 7 : permises;
        float pas = 64f / (n + 1);
        for (int i = 0; i < n; i++) {
            boolean plein = n == permises ? i < restantes : restantes > 0;
            if (plein != restants) continue;
            float x = 18 + pas * (i + 1);
            c.rewind();
            c.moveTo(x, 108);
            c.lineTo(x, 58);
            c.cubicTo(x, 34, 50 + (x - 50) * .55f, 22, 50, 16);
            trait(k, Math.min(2.4f, pas * .3f), plein ? ENCRE : FANTOME);
        }
    }

    @Override protected void onDraw(Canvas k) {
        float u = getWidth() / 122f;
        k.scale(u, u);
        k.translate(6, 0);
        float haut = -125 * Math.min(1, levee / .6f), vol = Math.max(0, (levee - .35f) / .65f);

        k.save();
        k.translate(0, haut);
        barreaux(k, false);
        k.restore();

        k.save();
        k.translate(26 + 75 * vol * vol, 62 - 85 * vol);
        k.scale(.55f, .55f);
        oiseau.setAlpha(Math.round(255 * (1 - vol * vol)));
        oiseau.draw(k);
        k.restore();

        k.save();
        k.translate(0, haut);
        barreaux(k, true);
        c.rewind();
        c.moveTo(18, 108);
        c.lineTo(18, 58);
        c.cubicTo(18, 32, 34, 20, 50, 16);
        c.cubicTo(66, 20, 82, 32, 82, 58);
        c.lineTo(82, 108);
        trait(k, 2.4f, ENCRE);
        c.rewind();
        c.moveTo(18, 58);
        c.quadTo(50, 64, 82, 58);
        c.moveTo(18, 84);
        c.quadTo(50, 90, 82, 84);
        c.addCircle(50, 8, 4, Path.Direction.CW);
        trait(k, 1.6f, ENCRE);
        k.restore();

        // plateau de bois, puis le feuillage par-dessus
        c.rewind();
        c.moveTo(12, 107);
        c.lineTo(88, 107);
        c.lineTo(85, 116);
        c.lineTo(15, 116);
        c.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(BOIS);
        k.drawPath(c, p);
        trait(k, 1.2f, ENCRE);
        feuillage.draw(k);
    }
}
