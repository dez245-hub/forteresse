// Forteresse — Copyright (C) 2026 DEZ245 — GPL-3.0-or-later
package ca.atelierdez.forteresse;

import java.util.Calendar;
import java.util.Iterator;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Le cerveau : règles, séances, statistiques, récompenses.
 * Aucune dépendance à Android : tout se teste sur un PC (voir tests/).
 * L'heure est toujours reçue en paramètre (millisecondes, heure du système).
 */
public class Moteur {
    public static final int LIBRE = 0;    // app sans barrière
    public static final int SEANCE = 1;   // séance en cours, il reste du temps
    public static final int PORTE = 2;    // il faut confirmer une ouverture
    public static final int EPUISE = 3;   // plus d'ouvertures : on peut passer quand même, et c'est noté

    static final long MIN = 60000L;
    static final int JOURS_GARDES = 400;

    private JSONObject e;

    public Moteur(String json) {
        try {
            e = json == null || json.length() == 0 ? new JSONObject() : new JSONObject(json);
        } catch (JSONException x) {
            e = new JSONObject();
        }
        try {
            for (String c : new String[] {"regles", "jours", "seances", "badges", "reglages"})
                if (e.optJSONObject(c) == null) e.put(c, new JSONObject());
            if (e.optJSONArray("palmares") == null) e.put("palmares", new JSONArray());
            if (e.optJSONArray("nouvelles") == null) e.put("nouvelles", new JSONArray());
            JSONObject r = e.getJSONObject("reglages");
            if (!r.has("objectif")) r.put("objectif", 45);   // minutes par jour, total des apps à barrière
            if (!r.has("souffle")) r.put("souffle", 5);      // secondes d'attente avant de pouvoir ouvrir
            if (!r.has("tolerance")) r.put("tolerance", 2);  // minutes pour revenir finir la même séance; 0 = jamais
            if (!r.has("verrou")) r.put("verrou", true);     // assouplissements remis au lendemain
        } catch (JSONException x) {
            throw new IllegalStateException(x);
        }
    }

    public synchronized String sauvegarde() { return e.toString(); }

    // ---------- dates ----------

    static String cle(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        return cle(c);
    }

    private static String cle(Calendar c) {
        int m = c.get(Calendar.MONTH) + 1, j = c.get(Calendar.DAY_OF_MONTH);
        return c.get(Calendar.YEAR) + (m < 10 ? "-0" : "-") + m + (j < 10 ? "-0" : "-") + j;
    }

    /** Midi du jour situé à `decalage` jours de t (midi évite les pièges du changement d'heure). */
    static long decaler(long t, int decalage) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        c.set(Calendar.HOUR_OF_DAY, 12);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DAY_OF_MONTH, decalage);
        return c.getTimeInMillis();
    }

    private static long minuitSuivant(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis();
    }

    /** 0 = lundi */
    private static int jourSemaine(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        return (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;
    }

    // ---------- accès ----------

    private JSONObject regles() { return e.optJSONObject("regles"); }
    private JSONObject jours() { return e.optJSONObject("jours"); }
    private JSONObject seances() { return e.optJSONObject("seances"); }
    private JSONObject reglages() { return e.optJSONObject("reglages"); }

    public synchronized int souffle() { return reglages().optInt("souffle"); }

    /** Fiche du jour. La crée au besoin : c'est là qu'on tourne la page de la veille. */
    private JSONObject jour(long t) throws JSONException {
        String k = cle(t);
        JSONObject j = jours().optJSONObject(k);
        if (j != null) return j;
        appliquerAttente(k);
        j = new JSONObject();
        j.put("apps", new JSONObject());
        j.put("obj", reglages().optInt("objectif"));
        j.put("n", regles().length());
        jours().put(k, j);
        tournerPage(t);
        String limite = cle(decaler(t, -JOURS_GARDES));
        JSONArray noms = jours().names();
        for (int i = 0; noms != null && i < noms.length(); i++)
            if (noms.getString(i).compareTo(limite) < 0) jours().remove(noms.getString(i));
        return j;
    }

    private JSONObject app(JSONObject jour, String pkg) throws JSONException {
        JSONObject apps = jour.getJSONObject("apps");
        JSONObject a = apps.optJSONObject(pkg);
        if (a == null) {
            a = new JSONObject();
            apps.put(pkg, a);
        }
        if (regles().has(pkg)) a.put("g", 1);
        return a;
    }

    private static void plus(JSONObject o, String c, long v) throws JSONException { o.put(c, o.optLong(c) + v); }

    // ---------- la barrière ----------

    /** À appeler dès que le service voit de l'activité : marque la journée comme suivie. */
    public synchronized void presence(long t) {
        try { jour(t); } catch (JSONException x) { throw new IllegalStateException(x); }
    }

    public synchronized int evaluer(String pkg, long t) {
        presence(t);
        JSONObject r = regles().optJSONObject(pkg);
        if (r == null) return LIBRE;
        JSONObject s = seances().optJSONObject(pkg);
        if (s != null) {
            long absence = s.has("sorti") ? t - s.optLong("sorti") : -1;
            boolean revenu = !s.has("sorti") || (absence >= -MIN && absence < tolerance() * MIN);
            if (s.optLong("reste") > 0 && revenu) {
                s.remove("sorti");
                return SEANCE;
            }
            seances().remove(pkg);
        }
        return ouverturesRestantes(pkg, t) > 0 ? PORTE : EPUISE;
    }

    public synchronized int ouverturesRestantes(String pkg, long t) {
        JSONObject r = regles().optJSONObject(pkg);
        return r == null ? 0 : Math.max(0, r.optInt("o") - ouverturesUtilisees(pkg, t));
    }

    public synchronized int ouverturesUtilisees(String pkg, long t) {
        JSONObject j = jours().optJSONObject(cle(t));
        JSONObject a = j == null ? null : j.optJSONObject("apps").optJSONObject(pkg);
        return a == null ? 0 : a.optInt("o");
    }

    public synchronized int ouverturesPermises(String pkg) {
        JSONObject r = regles().optJSONObject(pkg);
        return r == null ? 0 : r.optInt("o");
    }

    public synchronized int minutesParOuverture(String pkg) {
        JSONObject r = regles().optJSONObject(pkg);
        return r == null ? 0 : r.optInt("m");
    }

    /** L'utilisateur confirme : une ouverture est dépensée, la séance commence. */
    public synchronized boolean ouvrir(String pkg, long t) {
        if (evaluer(pkg, t) != PORTE) return false;
        try {
            plus(app(jour(t), pkg), "o", 1);
            seances().put(pkg, new JSONObject()
                .put("reste", minutesParOuverture(pkg) * MIN));
            return true;
        } catch (JSONException x) { throw new IllegalStateException(x); }
    }

    /** Passer quand même, malgré la limite d'ouvertures ou de temps. Jamais refusé, toujours noté. */
    public synchronized void passerQuandMeme(String pkg, long t) {
        if (!regles().has(pkg)) return;
        try {
            plus(app(jour(t), pkg), "p", 1);
            seances().put(pkg, new JSONObject().put("reste", minutesParOuverture(pkg) * MIN));
        } catch (JSONException x) { throw new IllegalStateException(x); }
    }

    /** L'utilisateur a renoncé devant la barrière. */
    public synchronized void eviter(String pkg, long t) {
        try {
            plus(app(jour(t), pkg), "e", 1);
            plus(e, "evites", 1);
            if (e.optLong("evites") >= 10) badge("non10", t);
            if (e.optLong("evites") >= 50) badge("non50", t);
        } catch (JSONException x) { throw new IllegalStateException(x); }
    }

    /** Ajoute `ms` de temps d'écran se terminant à `fin`; partage le temps si minuit passe au milieu. */
    public synchronized void crediter(String pkg, long fin, long ms) {
        if (ms <= 0) return;
        try {
            long t = fin - ms;
            while (t < fin) {
                long borne = Math.min(fin, minuitSuivant(t));
                plus(app(jour(t), pkg), "ms", borne - t);
                t = borne;
            }
            JSONObject s = seances().optJSONObject(pkg);
            if (s != null) s.put("reste", s.optLong("reste") - ms);
        } catch (JSONException x) { throw new IllegalStateException(x); }
    }

    /**
     * On est sorti de toutes les apps sauf `pkg` (null : de toutes). Le compte à rebours du retour
     * part à la première sortie; passer par d'autres apps ne le repart pas.
     */
    public synchronized void sortirSauf(String pkg, long t) {
        try {
            JSONArray noms = seances().names();
            for (int i = 0; noms != null && i < noms.length(); i++) {
                JSONObject s = seances().getJSONObject(noms.getString(i));
                if (!noms.getString(i).equals(pkg) && !s.has("sorti")) s.put("sorti", t);
            }
        } catch (JSONException x) { throw new IllegalStateException(x); }
    }

    public synchronized int tolerance() { return reglages().optInt("tolerance"); }

    /** Millisecondes restantes à la séance en cours (0 si aucune). */
    public synchronized long reste(String pkg) {
        JSONObject s = seances().optJSONObject(pkg);
        return s == null ? 0 : Math.max(0, s.optLong("reste"));
    }

    // ---------- paramètres ----------

    private boolean dejaUtilise(String pkg, long t) {
        JSONObject j = jours().optJSONObject(cle(t));
        JSONObject a = j == null ? null : j.optJSONObject("apps").optJSONObject(pkg);
        return a != null && (a.optInt("o") > 0 || a.optInt("e") > 0 || a.optInt("p") > 0);
    }

    /**
     * Fixe une règle. Resserrer s'applique tout de suite. Assouplir, avec le verrou et une app
     * déjà ouverte aujourd'hui, attend à demain. Retourne "maintenant" ou "demain".
     */
    public synchronized String regler(String pkg, String nom, int o, int m, long t) {
        o = Math.max(0, Math.min(50, o));
        m = Math.max(1, Math.min(240, m));
        presence(t);
        try {
            JSONObject r = regles().optJSONObject(pkg);
            if (r == null) {
                regles().put(pkg, new JSONObject().put("nom", nom).put("o", o).put("m", m));
                jour(t).put("n", regles().length());
                return "maintenant";
            }
            r.put("nom", nom);
            r.remove("attente");
            boolean plusMou = o > r.optInt("o") || m > r.optInt("m");
            if (plusMou && reglages().optBoolean("verrou") && dejaUtilise(pkg, t)) {
                r.put("attente", new JSONObject().put("depuis", cle(t)).put("o", o).put("m", m));
                return "demain";
            }
            r.put("o", o).put("m", m);
            return "maintenant";
        } catch (JSONException x) { throw new IllegalStateException(x); }
    }

    public synchronized String retirer(String pkg, long t) {
        presence(t);
        try {
            JSONObject r = regles().optJSONObject(pkg);
            if (r == null) return "maintenant";
            if (reglages().optBoolean("verrou") && dejaUtilise(pkg, t)) {
                r.put("attente", new JSONObject().put("depuis", cle(t)).put("retrait", true));
                return "demain";
            }
            regles().remove(pkg);
            seances().remove(pkg);
            return "maintenant";
        } catch (JSONException x) { throw new IllegalStateException(x); }
    }

    public synchronized void annulerAttente(String pkg) {
        JSONObject r = regles().optJSONObject(pkg);
        if (r != null) r.remove("attente");
    }

    private void appliquerAttente(String aujourdhui) throws JSONException {
        JSONArray noms = regles().names();
        for (int i = 0; noms != null && i < noms.length(); i++) {
            String pkg = noms.getString(i);
            JSONObject r = regles().getJSONObject(pkg), a = r.optJSONObject("attente");
            if (a == null || a.optString("depuis").equals(aujourdhui)) continue;
            if (a.optBoolean("retrait")) {
                regles().remove(pkg);
                seances().remove(pkg);
            } else {
                r.put("o", a.optInt("o")).put("m", a.optInt("m"));
                r.remove("attente");
            }
        }
        JSONObject g = reglages();
        if (g.has("verrouFin") && !g.optString("verrouFin").equals(aujourdhui)) {
            g.put("verrou", false);
            g.remove("verrouFin");
        }
    }

    public synchronized String reglage(String cle, int v, long t) {
        presence(t);
        try {
            JSONObject g = reglages();
            boolean verrou = g.optBoolean("verrou");
            if (cle.equals("objectif")) {
                v = Math.max(1, Math.min(1440, v));
                boolean plusMou = v > g.optInt("objectif");
                boolean entame = minutesControlees(jour(t)) > 0;
                g.put("objectif", v);
                if (plusMou && verrou && entame) return "demain";
                jour(t).put("obj", v);
            } else if (cle.equals("souffle")) {
                g.put("souffle", Math.max(0, Math.min(60, v)));
            } else if (cle.equals("tolerance")) {
                g.put("tolerance", Math.max(0, Math.min(15, v)));
            } else if (cle.equals("verrou")) {
                if (v == 0 && verrou) {
                    g.put("verrouFin", cle(t));
                    return "demain";
                }
                g.remove("verrouFin");
                g.put("verrou", v != 0);
            }
            return "maintenant";
        } catch (JSONException x) { throw new IllegalStateException(x); }
    }

    // ---------- objectifs, séries, récompenses ----------

    /** Temps du jour dans les apps à barrière, en ms. */
    private static long minutesControlees(JSONObject j) {
        long s = 0;
        JSONObject apps = j.optJSONObject("apps");
        for (Iterator<?> it = apps.keys(); it.hasNext();) {
            JSONObject a = apps.optJSONObject((String) it.next());
            if (a.optInt("g") == 1) s += a.optLong("ms");
        }
        return s;
    }

    /** Nombre de fois où on est passé quand même ce jour-là. */
    private static int passages(JSONObject j) {
        int n = 0;
        JSONObject apps = j.optJSONObject("apps");
        for (Iterator<?> it = apps.keys(); it.hasNext();) n += apps.optJSONObject((String) it.next()).optInt("p");
        return n;
    }

    static String foisQuandMeme(int n) { return n + (n > 1 ? " passages" : " passage") + " quand même"; }

    /** 1 = tenu (sous l'objectif et aucun passage quand même), 0 = pas tenu, -1 = pas suivi ou aucune barrière ce jour-là */
    private int tenu(String k) {
        JSONObject j = jours().optJSONObject(k);
        if (j == null || j.optInt("n") == 0) return -1;
        return passages(j) == 0 && minutesControlees(j) <= j.optInt("obj") * MIN ? 1 : 0;
    }

    /** Journées tenues de suite, terminées hier. Les jours non suivis ne brisent rien et ne comptent pas. */
    public synchronized int serie(long t) {
        if (tenu(cle(t)) == 0) return 0;
        int n = 0;
        for (int i = 1; i <= JOURS_GARDES; i++) {
            int r = tenu(cle(decaler(t, -i)));
            if (r == 0) break;
            if (r == 1) n++;
        }
        return n;
    }

    private boolean badge(String id, long t) throws JSONException {
        JSONObject b = e.getJSONObject("badges");
        if (b.has(id)) return false;
        b.put(id, cle(t));
        return true;
    }

    private void nouvelle(String titre, String texte) throws JSONException {
        e.getJSONArray("nouvelles").put(new JSONObject().put("titre", titre).put("texte", texte));
    }

    static String duree(long ms) {
        long m = Math.round(ms / (double) MIN);
        if (m < 60) return m + " min";
        return m / 60 + " h" + (m % 60 == 0 ? "" : (m % 60 < 10 ? " 0" : " ") + m % 60);
    }

    /** Premier signe de vie d'une nouvelle journée : bilan de la dernière journée suivie. */
    private void tournerPage(long t) throws JSONException {
        String dernier = null;
        for (int i = 1; i <= 7 && dernier == null; i++) {
            String k = cle(decaler(t, -i));
            if (tenu(k) >= 0) dernier = k;
        }
        if (dernier == null) return;
        JSONObject j = jours().getJSONObject(dernier);
        long ms = minutesControlees(j);
        if (tenu(dernier) == 1) {
            int s = serie(t);
            int[] paliers = {1, 3, 7, 14, 30, 100};
            String gagne = "";
            for (int p : paliers)
                if (s >= p && badge("cap" + p, t)) gagne = " " + Mots.BADGE + " : " + titreBadge("cap" + p) + ".";
            nouvelle(s > 1 ? "Bravo, tu gardes le cap" : "Bravo, objectif tenu",
                duree(ms) + " sur " + j.optInt("obj") + " min."
                + (s > 1 ? " " + s + " journées tenues de suite." : "") + gagne);
            JSONObject r = e.optJSONObject("recompense");
            if (r != null && !r.optBoolean("gagnee") && progres(r, t) >= r.optInt("jours")) {
                r.put("gagnee", true);
                nouvelle("Récompense gagnée", r.optString("texte"));
            }
        } else {
            nouvelle("Nouvelle journée, nouveau départ",
                duree(ms) + " la dernière fois, pour un objectif de " + j.optInt("obj") + " min"
                + (passages(j) > 0 ? ", avec " + foisQuandMeme(passages(j)) : "") + ". On reprend le cap.");
        }
        // Bilan hebdo, une seule fois par semaine
        long lundi = decaler(t, -jourSemaine(t));
        if (!cle(lundi).equals(e.optString("bilan"))) {
            long[] a = totalSemaine(decaler(lundi, -7)), b = totalSemaine(decaler(lundi, -14));
            if (a[1] > 0) {
                String txt = duree(a[0]) + " dans " + Mots.APPS + ", " + a[2] + " jours tenus sur " + a[1] + "."
                    + (a[3] > 0 ? " " + foisQuandMeme((int) a[3]) + "." : "");
                if (a[1] >= 5 && b[1] >= 5 && a[0] < b[0]) {
                    txt += " C'est " + duree(b[0] - a[0]) + " de moins que la semaine d'avant. Félicitations!";
                    badge("legere", t);
                }
                nouvelle("Ta semaine", txt);
            }
            e.put("bilan", cle(lundi));
        }
    }

    private static String titreBadge(String id) {
        for (String[] b : Mots.BADGES) if (b[0].equals(id)) return b[1];
        return id;
    }

    /** {ms contrôlées, jours suivis, jours tenus, passages quand même} */
    private long[] totalSemaine(long lundi) {
        long[] r = new long[4];
        for (int i = 0; i < 7; i++) {
            String k = cle(decaler(lundi, i));
            int v = tenu(k);
            if (v < 0) continue;
            r[0] += minutesControlees(jours().optJSONObject(k));
            r[1]++;
            r[2] += v;
            r[3] += passages(jours().optJSONObject(k));
        }
        return r;
    }

    private int progres(JSONObject r, long t) {
        int n = 0;
        String debut = r.optString("debut");
        for (int i = 1; i <= JOURS_GARDES; i++) {
            String k = cle(decaler(t, -i));
            if (k.compareTo(debut) < 0) break;
            if (tenu(k) == 1) n++;
        }
        return n;
    }

    public synchronized void fixerRecompense(String texte, int nb, long t) {
        try {
            e.put("recompense", new JSONObject().put("texte", texte)
                .put("jours", Math.max(1, Math.min(365, nb))).put("debut", cle(t)));
        } catch (JSONException x) { throw new IllegalStateException(x); }
    }

    public synchronized void abandonnerRecompense() { e.remove("recompense"); }

    public synchronized void reclamer(long t) {
        try {
            JSONObject r = e.optJSONObject("recompense");
            if (r == null || !r.optBoolean("gagnee")) return;
            e.getJSONArray("palmares").put(new JSONObject()
                .put("texte", r.optString("texte")).put("date", cle(t)));
            e.remove("recompense");
        } catch (JSONException x) { throw new IllegalStateException(x); }
    }

    /** Messages à afficher en notification; la file est vidée. Tableau de {titre, texte}. */
    public synchronized String[][] nouvelles() {
        JSONArray n = e.optJSONArray("nouvelles");
        String[][] r = new String[n.length()][];
        for (int i = 0; i < r.length; i++) {
            JSONObject o = n.optJSONObject(i);
            r[i] = new String[] {o.optString("titre"), o.optString("texte")};
        }
        try { e.put("nouvelles", new JSONArray()); } catch (JSONException x) { throw new IllegalStateException(x); }
        return r;
    }

    // ---------- ce que l'interface affiche ----------

    /** Tout ce que l'écran principal montre. `semaine` : 0 = cette semaine, -1 = la précédente… */
    public synchronized JSONObject vue(int semaine, long t) {
        presence(t);
        try {
            JSONObject v = new JSONObject();
            JSONObject j = jour(t);
            v.put("regles", regles());
            v.put("reglages", reglages());
            v.put("aujourdhui", new JSONObject().put("ms", minutesControlees(j))
                .put("obj", j.optInt("obj")).put("passages", passages(j)).put("apps", j.getJSONObject("apps")));
            v.put("serie", serie(t));
            v.put("evites", e.optLong("evites"));

            long lundi = decaler(t, -jourSemaine(t) + 7 * semaine);
            JSONArray js = new JSONArray();
            JSONObject noms = new JSONObject();
            for (int i = 0; i < 7; i++) {
                long d = decaler(lundi, i);
                String k = cle(d);
                JSONObject f = jours().optJSONObject(k);
                js.put(new JSONObject().put("date", k).put("etat", tenu(k))
                    .put("futur", k.compareTo(cle(t)) > 0).put("auj", k.equals(cle(t)))
                    .put("ms", f == null ? 0 : minutesControlees(f))
                    .put("obj", f == null ? 0 : f.optInt("obj"))
                    .put("apps", f == null ? new JSONObject() : f.getJSONObject("apps")));
            }
            long[] cette = totalSemaine(lundi), avant = totalSemaine(decaler(lundi, -7));
            v.put("semaine", new JSONObject().put("jours", js)
                .put("ms", cette[0]).put("suivis", cette[1]).put("tenus", cette[2]).put("passages", cette[3])
                .put("avantMs", avant[0]).put("avantSuivis", avant[1])
                .put("anterieure", jourAvant(cle(lundi))));

            JSONArray bs = new JSONArray();
            for (String[] b : Mots.BADGES)
                bs.put(new JSONObject().put("titre", b[1]).put("texte", b[2])
                    .put("date", e.getJSONObject("badges").optString(b[0], "")));
            v.put("badges", bs);
            JSONObject r = e.optJSONObject("recompense");
            if (r != null)
                v.put("recompense", new JSONObject().put("texte", r.optString("texte"))
                    .put("jours", r.optInt("jours")).put("gagnee", r.optBoolean("gagnee"))
                    .put("faits", r.optBoolean("gagnee") ? r.optInt("jours") : Math.min(r.optInt("jours"), progres(r, t))));
            v.put("palmares", e.getJSONArray("palmares"));
            return v;
        } catch (JSONException x) { throw new IllegalStateException(x); }
    }

    private boolean jourAvant(String k) {
        for (Iterator<?> it = jours().keys(); it.hasNext();)
            if (((String) it.next()).compareTo(k) < 0) return true;
        return false;
    }

    public synchronized String csv() {
        StringBuilder b = new StringBuilder("date;app;minutes;ouvertures;evitees;quand_meme;barriere;objectif_jour\n");
        JSONArray noms = jours().names();
        String[] ks = new String[noms == null ? 0 : noms.length()];
        for (int i = 0; i < ks.length; i++) ks[i] = noms.optString(i);
        java.util.Arrays.sort(ks);
        for (String k : ks) {
            JSONObject j = jours().optJSONObject(k), apps = j.optJSONObject("apps");
            for (Iterator<?> it = apps.keys(); it.hasNext();) {
                String p = (String) it.next();
                JSONObject a = apps.optJSONObject(p);
                b.append(k).append(';').append(p).append(';')
                    .append(Math.round(a.optLong("ms") / 6000.0) / 10.0).append(';')
                    .append(a.optInt("o")).append(';').append(a.optInt("e")).append(';').append(a.optInt("p")).append(';')
                    .append(a.optInt("g") == 1 ? "oui" : "non").append(';').append(j.optInt("obj")).append('\n');
            }
        }
        return b.toString();
    }
}
