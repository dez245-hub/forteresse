// Forteresse — Copyright (C) 2026 DEZ245 — GPL-3.0-or-later
package ca.atelierdez.forteresse;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Log;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** Un seul moteur partagé par l'écran et le service, rangé dans un fichier JSON privé. */
final class Donnees {
    private static Moteur moteur;

    private Donnees() {}

    private static AtomicFile fichier(Context c) {
        return new AtomicFile(new File(c.getApplicationContext().getFilesDir(), "forteresse.json"));
    }

    static synchronized Moteur moteur(Context c) {
        if (moteur == null) {
            String json = null;
            try {
                json = new String(fichier(c).readFully(), "UTF-8");
            } catch (IOException premierDemarrage) {
                // pas encore de fichier
            }
            moteur = new Moteur(json);
        }
        return moteur;
    }

    static synchronized void sauver(Context c) {
        if (moteur == null) return;
        AtomicFile f = fichier(c);
        FileOutputStream s = null;
        try {
            s = f.startWrite();
            s.write(moteur.sauvegarde().getBytes("UTF-8"));
            f.finishWrite(s);
        } catch (IOException x) {
            Log.e("Forteresse", "sauvegarde impossible", x);
            if (s != null) f.failWrite(s);
        }
    }
}
