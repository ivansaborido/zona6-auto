package es.zona6.marcador;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.car.app.CarContext;
import androidx.car.app.hardware.CarHardwareManager;
import androidx.car.app.hardware.common.CarValue;
import androidx.car.app.hardware.common.OnCarDataAvailableListener;
import androidx.car.app.hardware.info.CarInfo;
import androidx.car.app.hardware.info.EnergyLevel;
import androidx.car.app.hardware.info.Speed;

import java.util.Locale;
import java.util.concurrent.Executor;

/** Junta la velocidad y la energía que da el coche con el GPS del móvil, y lleva la cuenta del viaje. */
class Datos implements LocationListener {
    interface Salida {
        void enviar(String json);
    }

    private static final String TAG = "Marcador";
    private static final long CADUCA_MS = 5000;

    private final CarContext ctx;
    private final Salida salida;
    private final Handler reloj = new Handler(Looper.getMainLooper());
    private final Executor hilo = reloj::post;
    private final OnCarDataAvailableListener<Speed> oyeVelocidad = this::velocidad;
    private final OnCarDataAvailableListener<EnergyLevel> oyeEnergia = this::energia;

    private CarInfo coche;
    private boolean oyendoVelocidad;
    private boolean oyendoEnergia;
    private boolean oyendoGps;
    private boolean enMarcha;

    private double velCoche;
    private double velGps;
    private long tCoche;
    private long tGps;
    private long tEnergia;
    private Double rumbo;
    private Float gasolina;
    private Float bateria;
    private double km;
    private double segundos;
    private double maxima;
    private long tAnterior;

    Datos(CarContext ctx, Salida salida) {
        this.ctx = ctx;
        this.salida = salida;
    }

    /** Se puede llamar otra vez al conseguir permisos: solo conecta lo que falte. */
    void empezar() {
        if (!oyendoGps && tiene(Manifest.permission.ACCESS_FINE_LOCATION)) {
            try {
                ctx.getSystemService(LocationManager.class).requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 500, 0, this, Looper.getMainLooper());
                oyendoGps = true;
            } catch (RuntimeException e) {
                Log.w(TAG, "GPS no disponible", e);
            }
        }
        try {
            if (coche == null) coche = ctx.getCarService(CarHardwareManager.class).getCarInfo();
        } catch (RuntimeException e) {
            Log.w(TAG, "El coche no comparte datos", e);
        }
        if (coche != null && !oyendoVelocidad && tiene(Permisos.VELOCIDAD)) {
            try {
                coche.addSpeedListener(hilo, oyeVelocidad);
                oyendoVelocidad = true;
            } catch (RuntimeException e) {
                Log.w(TAG, "Sin velocidad del coche", e);
            }
        }
        if (coche != null && !oyendoEnergia && tiene(Permisos.ENERGIA)) {
            try {
                coche.addEnergyLevelListener(hilo, oyeEnergia);
                oyendoEnergia = true;
            } catch (RuntimeException e) {
                Log.w(TAG, "Sin nivel de energía", e);
            }
        }
        if (!enMarcha) {
            enMarcha = true;
            tAnterior = SystemClock.elapsedRealtime();
            reloj.post(paso);
        }
    }

    void parar() {
        enMarcha = false;
        reloj.removeCallbacks(paso);
        ctx.getSystemService(LocationManager.class).removeUpdates(this);
        try {
            if (oyendoVelocidad) coche.removeSpeedListener(oyeVelocidad);
            if (oyendoEnergia) coche.removeEnergyLevelListener(oyeEnergia);
        } catch (RuntimeException e) {
            Log.w(TAG, "Al soltar los datos del coche", e);
        }
        oyendoGps = oyendoVelocidad = oyendoEnergia = false;
    }

    void aCero() {
        km = segundos = maxima = 0;
    }

    private final Runnable paso = new Runnable() {
        @Override
        public void run() {
            if (!enMarcha) return;
            long ahora = SystemClock.elapsedRealtime();
            double dt = Math.min((ahora - tAnterior) / 1000.0, 5);
            tAnterior = ahora;
            boolean hayCoche = tCoche > 0 && ahora - tCoche < CADUCA_MS;
            boolean hayGps = tGps > 0 && ahora - tGps < CADUCA_MS;
            Double v = hayCoche ? Double.valueOf(velCoche) : hayGps ? Double.valueOf(velGps) : null;
            if (v != null) {
                km += v * dt / 3600;
                segundos += dt;
                maxima = Math.max(maxima, v);
            }
            salida.enviar(String.format(Locale.US,
                    "{v:%s,hd:%s,km:%.4f,sec:%.1f,mx:%.1f,fuel:%s,hv:%s,car:%b,gps:%b}",
                    num(v), num(hayGps ? rumbo : null), km, segundos, maxima,
                    num(gasolina), num(bateria), hayCoche || tEnergia > 0, hayGps));
            reloj.postDelayed(this, 250);
        }
    };

    private void velocidad(@NonNull Speed s) {
        // Primero la que enseña el cuadro del coche; si no la da, la real.
        Float ms = valor(s.getDisplaySpeedMetersPerSecond());
        if (ms == null) ms = valor(s.getRawSpeedMetersPerSecond());
        if (ms == null) return;
        velCoche = Math.abs(ms) * 3.6;
        tCoche = SystemClock.elapsedRealtime();
    }

    private void energia(@NonNull EnergyLevel e) {
        gasolina = valor(e.getFuelPercent());
        bateria = valor(e.getBatteryPercent());
        tEnergia = gasolina != null || bateria != null ? SystemClock.elapsedRealtime() : 0;
    }

    @Override
    public void onLocationChanged(@NonNull Location l) {
        if (!l.hasSpeed() || (l.hasAccuracy() && l.getAccuracy() > 60)) return;
        double kmh = l.getSpeed() * 3.6;
        velGps = kmh < 2 ? 0 : kmh;
        tGps = SystemClock.elapsedRealtime();
        if (l.hasBearing() && kmh > 5) rumbo = (double) l.getBearing();
    }

    // Obligatorios en móviles anteriores a Android 11.
    @Override
    public void onProviderEnabled(@NonNull String p) {
    }

    @Override
    public void onProviderDisabled(@NonNull String p) {
    }

    @Override
    public void onStatusChanged(String p, int estado, Bundle extras) {
    }

    private boolean tiene(String permiso) {
        return ctx.checkSelfPermission(permiso) == PackageManager.PERMISSION_GRANTED;
    }

    private static Float valor(CarValue<Float> c) {
        return c != null && c.getStatus() == CarValue.STATUS_SUCCESS ? c.getValue() : null;
    }

    private static String num(Number n) {
        return n == null || Double.isNaN(n.doubleValue()) ? "null"
                : String.format(Locale.US, "%.2f", n.doubleValue());
    }
}
