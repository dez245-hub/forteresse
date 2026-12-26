// Forteresse — Copyright (C) 2026 DEZ245 — GPL-3.0-or-later
package ca.atelierdez.forteresse;

/** Le vocabulaire de ce style. Aucun Android ici : le moteur s'en sert aussi dans les tests. */
final class Mots {
    static final String NOM = "Volière", BADGE = "Nouvel oiseau", APPS = "tes apps en cage", REFERME = "la cage se referme";

    /** id, titre, description */
    static final String[][] BADGES = {
        {"cap1", "Mésange à tête noire", "Une première journée sous ton objectif"},
        {"cap3", "Merle d'Amérique", "Trois journées tenues de suite"},
        {"cap7", "Chardonneret jaune", "Sept journées tenues de suite"},
        {"cap14", "Geai bleu", "Quatorze journées tenues de suite"},
        {"cap30", "Cardinal rouge", "Trente journées tenues de suite"},
        {"cap100", "Harfang des neiges", "Cent journées tenues de suite"},
        {"non10", "Sittelle à poitrine rousse", "Dix ouvertures laissées de côté"},
        {"non50", "Grand-duc d'Amérique", "Cinquante ouvertures laissées de côté"},
        {"legere", "Colibri à gorge rubis", "Une semaine plus légère que celle d'avant"},
    };

    private Mots() {}
}
