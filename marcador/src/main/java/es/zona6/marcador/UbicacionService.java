package es.zona6.marcador;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

/** Aviso fijo que permite usar el GPS mientras el marcador está en el coche. */
public class UbicacionService extends Service {
    private static final String CANAL = "marcador";

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CANAL, "Marcador en marcha", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, CANAL)
                .setSmallIcon(R.drawable.ic_luz)
                .setContentTitle("Marcador Retro")
                .setContentText("Midiendo la velocidad")
                .setOngoing(true)
                .build();
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            } else {
                startForeground(1, n);
            }
        } catch (RuntimeException e) {
            Log.w("Marcador", "Android no permite el servicio de ubicación", e);
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }
}
