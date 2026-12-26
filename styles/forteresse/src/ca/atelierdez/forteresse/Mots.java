// Forteresse — Copyright (C) 2026 DEZ245 — GPL-3.0-or-later
package ca.atelierdez.forteresse;

/** Le vocabulaire de ce style. Aucun Android ici : le moteur s'en sert aussi dans les tests. */
final class Mots {
    static final String NOM = "Forteresse", BADGE = "Badge", APPS = "tes apps à porte", REFERME = "la porte se referme";

    /** id, titre, description */
    static final String[][] BADGES = {
        {"cap1", "Première pierre", "Une première journée sous ton objectif"},
        {"cap3", "Le muret", "Trois journées tenues de suite"},
        {"cap7", "La tour de guet", "Sept journées tenues de suite"},
        {"cap14", "Le rempart", "Quatorze journées tenues de suite"},
        {"cap30", "Le donjon", "Trente journées tenues de suite"},
        {"cap100", "La citadelle", "Cent journées tenues de suite"},
        {"non10", "Portier", "Dix ouvertures laissées de côté"},
        {"non50", "Maître des clés", "Cinquante ouvertures laissées de côté"},
        {"legere", "Semaine plus légère", "Moins de temps que la semaine d'avant"},
    };

    private Mots() {}
}
