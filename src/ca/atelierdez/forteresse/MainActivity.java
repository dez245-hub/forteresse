// Forteresse — Copyright (C) 2026 DEZ245 — GPL-3.0-or-later
package ca.atelierdez.forteresse;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebView;
import java.io.ByteArrayOutputStream;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** L'écran principal : une page locale (assets/index.html) branchée sur le moteur. */
public class MainActivity extends Activity {
    private WebView web;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        web.setBackgroundColor(Dessin.FOND);
        // fond pâle : icônes foncées dans les barres du système (état 0x2000, navigation 0x10)
        if (Dessin.CLAIR) web.setSystemUiVisibility(0x2000 | 0x10);
        web.getSettings().setJavaScriptEnabled(true);
        web.addJavascriptInterface(new Pont(), "Pont");
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
    }

    @Override protected void onResume() {
        super.onResume();
        web.evaluateJavascript("window.rafraichir&&rafraichir()", null);
    }

    @Override protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        web.evaluateJavascript("window.retour?retour():false", new ValueCallback<String>() {
            @Override public void onReceiveValue(String v) {
                if (!"true".equals(v)) finish();
            }
        });
    }

    private void aller(final Intent i) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                try { startActivity(i); } catch (android.content.ActivityNotFoundException x) {
                    startActivity(new Intent(Settings.ACTION_SETTINGS));
                }
            }
        });
    }

    /** Les seules fonctions que la page peut appeler. */
    class Pont {
        private final Moteur m = Donnees.moteur(MainActivity.this);

        private long t() { return System.currentTimeMillis(); }

        private String garder(String r) {
            Donnees.sauver(MainActivity.this);
            return r;
        }

        @JavascriptInterface public String vue(int semaine) throws JSONException {
            String permis = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            ComponentName moi = new ComponentName(MainActivity.this, Garde.class);
            boolean permission = permis != null
                && (permis.contains(moi.flattenToString()) || permis.contains(moi.flattenToShortString()));
            boolean notif = Build.VERSION.SDK_INT < 33
                || checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
            return m.vue(semaine, t()).put("permission", permission).put("actif", Garde.actif)
                .put("notif", notif).toString();
        }

        @JavascriptInterface public String regler(String pkg, String nom, int o, int min) { return garder(m.regler(pkg, nom, o, min, t())); }
        @JavascriptInterface public String retirer(String pkg) { return garder(m.retirer(pkg, t())); }
        @JavascriptInterface public void annulerAttente(String pkg) { m.annulerAttente(pkg); garder(null); }
        @JavascriptInterface public String reglage(String cle, int v) { return garder(m.reglage(cle, v, t())); }
        @JavascriptInterface public void fixerRecompense(String texte, int jours) { m.fixerRecompense(texte, jours, t()); garder(null); }
        @JavascriptInterface public void abandonnerRecompense() { m.abandonnerRecompense(); garder(null); }
        @JavascriptInterface public void reclamer() { m.reclamer(t()); garder(null); }
        @JavascriptInterface public String nom(String pkg) { return Garde.nomDe(MainActivity.this, pkg); }

        /** Apps qu'on peut mettre derrière une porte. Accueil, Téléphone et Paramètres restent toujours libres. */
        @JavascriptInterface public String apps() throws JSONException {
            PackageManager pm = getPackageManager();
            Set<String> exclus = new HashSet<String>();
            exclus.add(getPackageName());
            exclus.add("com.android.settings");
            TelecomManager tel = (TelecomManager) getSystemService(TELECOM_SERVICE);
            if (tel != null && tel.getDefaultDialerPackage() != null) exclus.add(tel.getDefaultDialerPackage());
            for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0))
                exclus.add(r.activityInfo.packageName);
            JSONArray l = new JSONArray();
            for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
                String p = r.activityInfo.packageName;
                if (exclus.add(p)) l.put(new JSONObject().put("pkg", p).put("nom", Garde.nomDe(MainActivity.this, p)));
            }
            return l.toString();
        }

        @JavascriptInterface public String icone(String pkg) {
            try {
                Drawable d = getPackageManager().getApplicationIcon(pkg);
                Bitmap b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
                d.setBounds(0, 0, 96, 96);
                d.draw(new Canvas(b));
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                b.compress(Bitmap.CompressFormat.PNG, 100, o);
                return "data:image/png;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP);
            } catch (PackageManager.NameNotFoundException x) {
                return "";
            }
        }

        @JavascriptInterface public void ouvrirAccessibilite() { aller(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }

        @JavascriptInterface public void ouvrirInfos() {
            aller(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        }

        @JavascriptInterface public void demanderNotif() {
            if (Build.VERSION.SDK_INT < 33) return;
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 1);
                }
            });
        }

        @JavascriptInterface public void exporter() {
            aller(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, Mots.NOM + ".csv").putExtra(Intent.EXTRA_TEXT, m.csv()), "Exporter mes stats"));
        }
    }
}
