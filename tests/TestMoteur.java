import ca.atelierdez.forteresse.Moteur;
import java.util.*;
import org.json.*;

public class TestMoteur {
    static int ok, ko;
    static void v(String nom, Object attendu, Object recu) {
        if (attendu.equals(recu)) ok++;
        else { ko++; System.out.println("ÉCHEC " + nom + " : attendu " + attendu + ", reçu " + recu); }
    }
    static long d(int a, int m, int j, int h, int min) { return new GregorianCalendar(a, m - 1, j, h, min).getTimeInMillis(); }
    static final long MIN = 60000;
    static final String FB = "com.facebook.katana", IG = "com.instagram.android";
    static long ms(Moteur m, long t) throws Exception { return m.vue(0, t).getJSONObject("aujourdhui").getLong("ms"); }

    public static void main(String[] x) throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Toronto"));
        long t = d(2026, 12, 21, 9, 0); // lundi
        Moteur m = new Moteur(null);
        v("sans règle", Moteur.LIBRE, m.evaluer(FB, t));
        m.regler(FB, "Facebook", 2, 10, t);
        v("porte", Moteur.PORTE, m.evaluer(FB, t));
        v("ouvre", true, m.ouvrir(FB, t));
        v("séance", Moteur.SEANCE, m.evaluer(FB, t));
        v("pas de double dépense", false, m.ouvrir(FB, t));
        t += 4 * MIN; m.crediter(FB, t, 4 * MIN);
        v("reste 6", 6 * MIN, m.reste(FB));
        m.sortirSauf(FB, t);
        v("toujours dedans", Moteur.SEANCE, m.evaluer(FB, t));
        m.sortirSauf(null, t);
        v("retour rapide", Moteur.SEANCE, m.evaluer(FB, t + MIN));
        v("même minutes", 6 * MIN, m.reste(FB));
        v("retour gratuit pour la même séance seulement", 1, m.ouverturesRestantes(FB, t));
        m.sortirSauf(null, t); m.sortirSauf(IG, t + MIN);
        v("changer d'app ne repart pas le compte", Moteur.PORTE, m.evaluer(FB, t + 2 * MIN));
        Moteur z = new Moteur(null); z.reglage("tolerance", 0, t); z.regler(FB, "F", 2, 10, t);
        z.ouvrir(FB, t); z.sortirSauf(null, t);
        v("tolérance zéro", Moteur.PORTE, z.evaluer(FB, t));
        v("sorti = fini", Moteur.PORTE, m.evaluer(FB, t));
        v("une ouverture brûlée", 1, m.ouverturesRestantes(FB, t));
        t += 5 * MIN; m.ouvrir(FB, t);
        t += 10 * MIN; m.crediter(FB, t, 10 * MIN);
        v("temps écoulé", 0L, m.reste(FB));
        v("plus d'ouvertures", Moteur.EPUISE, m.evaluer(FB, t));
        v("total jour", 14 * MIN, ms(m, t));

        // passer quand même : jamais refusé, noté, et la journée n'est plus tenue
        Moteur q2 = new Moteur(m.sauvegarde());
        q2.passerQuandMeme(FB, t);
        v("passé quand même", Moteur.SEANCE, q2.evaluer(FB, t));
        v("séance normale", 10 * MIN, q2.reste(FB));
        q2.sortirSauf(null, t);
        v("encore possible", Moteur.EPUISE, q2.evaluer(FB, t + 5 * MIN));
        q2.passerQuandMeme(FB, t + 5 * MIN);
        JSONObject qs = q2.vue(0, t).getJSONObject("semaine");
        v("deux passages", 2, qs.getInt("passages")); v("pas tenue", 0, qs.getInt("tenus"));
        q2.presence(d(2026, 12, 22, 8, 0));
        v("bilan honnête", true, q2.nouvelles()[0][1].contains("avec 2 passages quand même"));

        // verrou
        v("assouplir attend", "demain", m.regler(FB, "Facebook", 5, 10, t));
        v("toujours bloqué", Moteur.EPUISE, m.evaluer(FB, t));
        v("resserrer immédiat", "maintenant", m.regler(FB, "Facebook", 1, 10, t));
        m.regler(FB, "Facebook", 5, 15, t);
        v("retrait attend", "demain", m.retirer(FB, t));
        m.regler(FB, "Facebook", 5, 15, t);
        v("verrou off attend", "demain", m.reglage("verrou", 0, t));
        long dem = d(2026, 12, 22, 8, 0);
        v("lendemain rouvert", Moteur.PORTE, m.evaluer(FB, dem));
        v("5 ouvertures", 5, m.ouverturesRestantes(FB, dem));
        v("15 min", 15, m.minutesParOuverture(FB));
        m.ouvrir(FB, dem);
        v("verrou levé", "maintenant", m.regler(FB, "Facebook", 9, 15, dem));
        String[][] n = m.nouvelles();
        v("bravo", "Bravo, objectif tenu", n[0][0]);
        v("file vidée", 0, m.nouvelles().length);

        // minuit coupé en deux, séance qui continue
        m = new Moteur(null); long soir = d(2026, 12, 21, 23, 50);
        m.regler(IG, "Instagram", 3, 30, soir); m.ouvrir(IG, soir);
        m.crediter(IG, d(2026, 12, 22, 0, 10), 20 * MIN);
        v("minuit", 10 * MIN, ms(m, d(2026, 12, 22, 0, 10)));
        v("séance traverse minuit", Moteur.SEANCE, m.evaluer(IG, d(2026, 12, 22, 0, 10)));
        // survie au redémarrage
        m = new Moteur(m.sauvegarde());
        v("persistance", 10 * MIN, m.reste(IG));
        v("json brisé", Moteur.LIBRE, new Moteur("{oups").evaluer(IG, soir));

        // séries, badges, récompense, bilan hebdo, passage à l'heure d'été (8 mars 2026)
        m = new Moteur(null);
        long t0 = d(2026, 3, 2, 12, 0);
        m.regler(FB, "Facebook", 5, 60, t0); m.reglage("objectif", 30, t0);
        m.fixerRecompense("Un vinyle", 7, t0);
        List<String> titres = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            long j = d(2026, 3, 2 + i, 12, 0);
            m.ouvrir(FB, j); m.crediter(FB, j + 25 * MIN, (i < 7 ? 25 : 15) * MIN);
            m.sortirSauf(null, j + 25 * MIN);
            for (String[] q : m.nouvelles()) titres.add(q[0] + "|" + q[1]);
        }
        long fin = d(2026, 3, 16, 9, 0);
        m.presence(fin);
        for (String[] q : m.nouvelles()) titres.add(q[0] + "|" + q[1]);
        v("série 14", 14, m.serie(fin));
        v("récompense annoncée une fois", 1L, titres.stream().filter(s -> s.startsWith("Récompense")).count());
        v("deux bilans", 2L, titres.stream().filter(s -> s.startsWith("Ta semaine")).count());
        v("semaine légère", true, titres.get(titres.size() - 1).contains("1 h 10 de moins"));
        JSONObject w = m.vue(-1, fin).getJSONObject("semaine");
        v("7 suivis", 7, w.getInt("suivis")); v("105 min", 105 * MIN, w.getLong("ms"));
        v("avant 175", 175 * MIN, w.getLong("avantMs"));
        m.reclamer(fin);
        v("palmarès", 1, m.vue(0, fin).getJSONArray("palmares").length());
        v("plus de récompense", false, m.vue(0, fin).has("recompense"));
        // dépassement brise la série; jours sans suivi neutres
        m.ouvrir(FB, fin); m.crediter(FB, fin + 31 * MIN, 31 * MIN);
        v("série brisée", 0, m.serie(fin + 31 * MIN));
        long apres = d(2026, 3, 19, 9, 0); m.presence(apres);
        v("nouveau départ", "Nouvelle journée, nouveau départ", m.nouvelles()[0][0]);
        v("série après trou", 0, m.serie(apres));
        v("série reprend", 1, m.serie(d(2026, 3, 20, 9, 0)));
        // objectif relevé en cours de journée
        m.ouvrir(FB, apres); m.crediter(FB, apres + MIN, MIN);
        v("objectif relevé", "demain", m.reglage("objectif", 90, apres));
        v("obj du jour inchangé", 30, m.vue(0, apres).getJSONObject("aujourdhui").getInt("obj"));
        for (int i = 0; i < 10; i++) m.eviter(FB, apres);
        v("évités", 10L, m.vue(0, apres).getLong("evites"));
        v("csv", true, m.csv().contains("2026-03-02;com.facebook.katana;25.0;1;0;0;oui;30"));
        System.out.println(ok + " tests réussis, " + ko + " échoués");
        if (ko > 0) System.exit(1);
    }
}
