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
import android.graphics.RectF;
import android.view.View;

/** Une barre par ouverture permise; les barres pâles sont celles qui restent. */
public class Dessin extends View {
    static final int FOND = Color.rgb(14, 13, 12), ENCRE = Color.rgb(232, 224, 208), PALE = Color.rgb(165, 156, 142);
    static final boolean CLAIR = false;
    static final String POLICE = "UnifrakturCook-Bold.ttf";
    static final int LARGEUR = 210, HAUTEUR = 210; // dp
    private static final int MUR = Color.rgb(38, 35, 32), SOMBRE = Color.rgb(74, 68, 62);

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mur = new Path(), arche = new Path();
    private final int permises, restantes;
    private float levee;

    Dessin(Context c, int permises, int restantes) {
        super(c);
        this.permises = permises;
        this.restantes = restantes;
    }

    public void setLevee(float v) { levee = v; invalidate(); }
    public float getLevee() { return levee; }

    void lever(final Runnable apres) {
        ObjectAnimator a = ObjectAnimator.ofFloat(this, "levee", 0f, 1f);
        a.setDuration(450);
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator x) { apres.run(); }
        });
        a.start();
    }

    @Override protected void onDraw(Canvas k) {
        float u = getWidth() / 100f;
        k.scale(u, u);
        // muraille crénelée
        mur.rewind();
        mur.moveTo(4, 98);
        mur.lineTo(4, 8);
        for (int i = 0; i < 4; i++) {
            float x = 4 + i * 25.33f;
            mur.lineTo(x, 8); mur.lineTo(x + 16, 8);
            if (i < 3) { mur.lineTo(x + 16, 20); mur.lineTo(x + 25.33f, 20); }
        }
        mur.lineTo(96, 98);
        mur.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(MUR);
        k.drawPath(mur, p);
        // arche
        arche.rewind();
        arche.moveTo(22, 98);
        arche.lineTo(22, 58);
        arche.arcTo(new RectF(22, 30, 78, 86), 180, 180);
        arche.lineTo(78, 98);
        arche.close();
        p.setColor(FOND);
        k.drawPath(arche, p);
        // herse
        k.save();
        k.clipPath(arche);
        k.translate(0, -72 * levee);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.6f);
        p.setColor(SOMBRE);
        k.drawLine(22, 50, 78, 50, p);
        k.drawLine(22, 68, 78, 68, p);
        k.drawLine(22, 86, 78, 86, p);
        int n = permises < 1 || permises > 12 ? 7 : permises;
        float pas = 56f / (n + 1);
        p.setStrokeWidth(Math.min(4f, pas * .5f));
        for (int i = 0; i < n; i++) {
            boolean pale = n == permises ? i < restantes : restantes > 0;
            p.setColor(pale ? ENCRE : SOMBRE);
            float x = 22 + pas * (i + 1);
            k.drawLine(x, 28, x, 94, p);
        }
        k.restore();
    }
}
