// Forteresse — Copyright (C) 2026 DEZ245 — GPL-3.0-or-later
package ca.atelierdez.forteresse;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Le garde : sait quelle app est à l'avant, compte le temps, ferme la porte.
 * Il reçoit seulement les changements de fenêtre; il ne lit jamais le contenu de l'écran.
 */
public class Garde extends AccessibilityService implements Porte.Reponse {
    static volatile boolean actif;

    private final Handler horloge = new Handler(Looper.getMainLooper());
    private final Set<String> ignores = new HashSet<String>();
    private final Set<String> accueils = new HashSet<String>();
    private final Map<String, Boolean> comptables = new HashMap<String, Boolean>();
    private Moteur moteur;
    private Porte porte;
    private String avant;          // app à l'avant-plan
    private long depuis;           // début du segment compté (elapsedRealtime), 0 = rien à compter
    private boolean averti;        // « encore 1 minute » déjà dit
    private long derniereSauvegarde;
    private String quittee;        // app qu'on vient de renvoyer à l'accueil…
    private long quitteeJusqua;    // …et dont on ignore les derniers soubresauts

    private final AudioManager.OnAudioFocusChangeListener son = new AudioManager.OnAudioFocusChangeListener() {
        @Override public void onAudioFocusChange(int etat) {}
    };

    private final Runnable tic = new Runnable() {
        @Override public void run() { tic(); }
    };

    private final Runnable lacher = new Runnable() {
        @Override public void run() {
            if (porte.visible()) { fermerPorte(); avant = null; }
        }
    };

    private final BroadcastReceiver ecran = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) {
                arreter();
                fermerPorte();
                moteur.sortirSauf(null, System.currentTimeMillis()); // éteindre l'écran, c'est sortir
                Donnees.sauver(Garde.this);
            } else if (!verrouille()) {
                demarrer();
            }
        }
    };

    @Override protected void onServiceConnected() {
        moteur = Donnees.moteur(this);
        porte = new Porte(this, this);
        ignores.add("android");
        ignores.add("com.android.systemui");
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        for (InputMethodInfo m : imm.getEnabledInputMethodList()) ignores.add(m.getPackageName());
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo r : getPackageManager().queryIntentActivities(home, 0))
            accueils.add(r.activityInfo.packageName);
        // L'app Paramètres se déclare parfois comme accueil de secours : on veut quand même la compter.
        accueils.remove("com.android.settings");
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(ecran, f);
        actif = true;
        moteur.sortirSauf(null, System.currentTimeMillis());
        moteur.presence(System.currentTimeMillis());
        Donnees.sauver(this);
    }

    @Override public boolean onUnbind(Intent i) {
        actif = false;
        horloge.removeCallbacksAndMessages(null);
        if (moteur != null) {
            arreter();
            fermerPorte();
            Donnees.sauver(this);
            try { unregisterReceiver(ecran); } catch (IllegalArgumentException dejaFait) { /* rien */ }
        }
        return super.onUnbind(i);
    }

    @Override public void onInterrupt() {}

    @Override public void onAccessibilityEvent(AccessibilityEvent ev) {
        if (moteur == null || ev.getPackageName() == null) return;
        if (ev.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        String p = ev.getPackageName().toString();
        if (ignores.contains(p)) return;
        if (p.equals(getPackageName()) && porte.visible()) return; // c'est notre propre porte
        if (p.equals(quittee) && SystemClock.elapsedRealtime() < quitteeJusqua) return;
        if (p.equals(avant)) {
            if (depuis == 0 && !porte.visible()) demarrer();
            return;
        }
        arreter();
        fermerPorte();
        // Une fenêtre du système (permission, partage, appel entrant) met la séance en pause;
        // l'accueil ou une autre app compte comme une sortie.
        if (!passagere(p)) moteur.sortirSauf(p, System.currentTimeMillis());
        avant = p;
        demarrer();
    }

    // ---------- compter le temps ----------

    private boolean verrouille() {
        return ((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).isKeyguardLocked();
    }

    private boolean comptable(String p) {
        Boolean b = comptables.get(p);
        if (b == null) {
            b = !accueils.contains(p) && !p.equals(getPackageName())
                && getPackageManager().getLaunchIntentForPackage(p) != null;
            comptables.put(p, b);
        }
        return b;
    }

    /** Fenêtre du système sans icône propre : on n'a pas vraiment quitté l'app. */
    private boolean passagere(String p) {
        return !accueils.contains(p) && !p.equals(getPackageName()) && !comptable(p);
    }

    private void demarrer() {
        if (avant == null || depuis != 0 || porte.visible()) return;
        if (!((PowerManager) getSystemService(POWER_SERVICE)).isInteractive()) return;
        int etat = moteur.evaluer(avant, System.currentTimeMillis());
        Bulletin.publier(this, moteur);
        if (etat == Moteur.PORTE || etat == Moteur.EPUISE) {
            montrerPorte(etat == Moteur.PORTE ? Porte.CHOIX : Porte.EPUISEE);
            return;
        }
        if (etat == Moteur.LIBRE && !comptable(avant)) return;
        depuis = SystemClock.elapsedRealtime();
        if (etat == Moteur.SEANCE) {
            averti = moteur.reste(avant) <= 60000;
            horloge.postDelayed(tic, 1000);
        }
    }

    /** Verse le temps écoulé au moteur. */
    private void verser() {
        if (depuis == 0) return;
        long n = SystemClock.elapsedRealtime();
        moteur.crediter(avant, System.currentTimeMillis(), n - depuis);
        depuis = n;
    }

    private void arreter() {
        horloge.removeCallbacks(tic);
        if (depuis == 0) return;
        verser();
        depuis = 0;
        Donnees.sauver(this);
    }

    private void tic() {
        verser();
        long reste = moteur.reste(avant);
        if (reste <= 0) {
            arreter();
            montrerPorte(Porte.ECOULE);
            return;
        }
        if (!averti && reste <= 60000) {
            averti = true;
            Toast.makeText(this, "Encore 1 minute, puis " + Mots.REFERME + ".", Toast.LENGTH_LONG).show();
        }
        long n = SystemClock.elapsedRealtime();
        if (n - derniereSauvegarde > 30000) {
            derniereSauvegarde = n;
            Donnees.sauver(this);
        }
        horloge.postDelayed(tic, Math.min(1000, reste));
    }

    // ---------- la porte ----------

    private void montrerPorte(int mode) {
        long t = System.currentTimeMillis();
        porte.montrer(mode, nomDe(this, avant), moteur.ouverturesRestantes(avant, t),
            moteur.ouverturesPermises(avant), moteur.minutesParOuverture(avant), moteur.souffle(),
            moteur.tolerance());
        // Met en pause la vidéo ou la musique qui jouerait derrière la porte.
        ((AudioManager) getSystemService(AUDIO_SERVICE)).requestAudioFocus(son,
            AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
        Donnees.sauver(this);
    }

    private void fermerPorte() {
        horloge.removeCallbacks(lacher);
        if (!porte.visible()) return;
        porte.cacher();
        ((AudioManager) getSystemService(AUDIO_SERVICE)).abandonAudioFocus(son);
    }

    @Override public void ouvrir(boolean quandMeme) {
        if (avant != null) {
            if (quandMeme) moteur.passerQuandMeme(avant, System.currentTimeMillis());
            else moteur.ouvrir(avant, System.currentTimeMillis());
        }
        fermerPorte();
        demarrer();
        Donnees.sauver(this);
    }

    @Override public void partir(boolean renonce) {
        if (avant != null) {
            if (renonce) moteur.eviter(avant, System.currentTimeMillis());
            quittee = avant;
            quitteeJusqua = SystemClock.elapsedRealtime() + 700;
        }
        performGlobalAction(GLOBAL_ACTION_HOME);
        // La porte tombe quand l'accueil apparaît; ceci est le filet de sécurité.
        horloge.postDelayed(lacher, 1200);
        Donnees.sauver(this);
    }

    static String nomDe(Context c, String pkg) {
        PackageManager pm = c.getPackageManager();
        try {
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException x) {
            return pkg;
        }
    }
}
