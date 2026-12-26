// Forteresse — Copyright (C) 2026 DEZ245 — GPL-3.0-or-later
package ca.atelierdez.forteresse;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/** Les bravos et les bilans, en notifications discrètes. */
final class Bulletin {
    private static final String CANAL = "bravos";

    private Bulletin() {}

    static void publier(Context c, Moteur m) {
        String[][] ns = m.nouvelles();
        if (ns.length == 0) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        PendingIntent ouvrir = PendingIntent.getActivity(c, 0,
            new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE);
        try {
            // Les canaux datent d'Android 8; on compile avec l'API 23 d'Ubuntu, d'où la réflexion.
            Class<?> canal = Class.forName("android.app.NotificationChannel");
            Object k = canal.getConstructor(String.class, CharSequence.class, int.class)
                .newInstance(CANAL, "Bravos et bilans", 2 /* discret */);
            NotificationManager.class.getMethod("createNotificationChannel", canal).invoke(nm, k);
            int id = (int) (System.currentTimeMillis() / 1000);
            for (String[] n : ns) {
                Notification.Builder b = Notification.Builder.class
                    .getConstructor(Context.class, String.class).newInstance(c, CANAL);
                nm.notify(id++, b.setSmallIcon(R.drawable.notif).setContentTitle(n[0]).setContentText(n[1])
                    .setStyle(new Notification.BigTextStyle().bigText(n[1]))
                    .setContentIntent(ouvrir).setAutoCancel(true).build());
            }
        } catch (Exception x) {
            Log.e("Forteresse", "notification impossible", x);
        }
        Donnees.sauver(c);
    }
}
