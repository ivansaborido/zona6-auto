package es.zona6.marcador;

import android.annotation.SuppressLint;
import android.app.Presentation;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.util.Log;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.car.app.AppManager;
import androidx.car.app.CarContext;
import androidx.car.app.Screen;
import androidx.car.app.SurfaceCallback;
import androidx.car.app.SurfaceContainer;
import androidx.car.app.model.Action;
import androidx.car.app.model.ActionStrip;
import androidx.car.app.model.CarIcon;
import androidx.car.app.model.OnClickListener;
import androidx.car.app.model.Template;
import androidx.car.app.navigation.model.NavigationTemplate;
import androidx.core.graphics.drawable.IconCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import java.util.Locale;

/** Dibuja assets/marcador.html en la superficie que Android Auto cede a la app. */
public class MarcadorScreen extends Screen implements SurfaceCallback, DefaultLifecycleObserver {
    private static final String TAG = "Marcador";

    private final Datos datos;
    private VirtualDisplay pantalla;
    private Presentation ventana;
    private WebView web;
    private boolean lista;
    private int ancho;
    private int alto;
    private Rect zona;

    public MarcadorScreen(@NonNull CarContext c) {
        super(c);
        datos = new Datos(c, json -> js("window.marca&&marca(" + json + ")"));
        getLifecycle().addObserver(this);
        c.getCarService(AppManager.class).setSurfaceCallback(this);
    }

    @Override
    public void onCreate(@NonNull LifecycleOwner o) {
        // Mantiene el GPS activo con el móvil bloqueado. Si Android no deja, se sigue sin él.
        try {
            getCarContext().startService(new Intent(getCarContext(), UbicacionService.class));
        } catch (RuntimeException e) {
            Log.w(TAG, "Sin servicio de ubicación", e);
        }
        datos.empezar();
        if (!Permisos.faltan(getCarContext()).isEmpty()) {
            try {
                getCarContext().requestPermissions(Permisos.faltan(getCarContext()),
                        (dados, negados) -> datos.empezar());
            } catch (RuntimeException e) {
                Log.w(TAG, "No se pueden pedir permisos desde el coche", e);
            }
        }
    }

    @Override
    public void onDestroy(@NonNull LifecycleOwner o) {
        datos.parar();
        cerrar();
        getCarContext().stopService(new Intent(getCarContext(), UbicacionService.class));
    }

    @NonNull
    @Override
    public Template onGetTemplate() {
        return new NavigationTemplate.Builder()
                .setActionStrip(new ActionStrip.Builder()
                        .addAction(boton(R.drawable.ic_luz, () -> js("window.boton&&boton('luz')")))
                        .addAction(boton(R.drawable.ic_aviso, () -> js("window.boton&&boton('aviso')")))
                        .addAction(boton(R.drawable.ic_cero, datos::aCero))
                        .build())
                .build();
    }

    private Action boton(int icono, OnClickListener alPulsar) {
        return new Action.Builder()
                .setIcon(new CarIcon.Builder(IconCompat.createWithResource(getCarContext(), icono)).build())
                .setOnClickListener(alPulsar)
                .build();
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    public void onSurfaceAvailable(@NonNull SurfaceContainer s) {
        cerrar();
        if (s.getSurface() == null || s.getWidth() <= 0 || s.getHeight() <= 0) return;
        ancho = s.getWidth();
        alto = s.getHeight();
        try {
            pantalla = getCarContext().getSystemService(DisplayManager.class).createVirtualDisplay(
                    "marcador", ancho, alto, Math.max(s.getDpi(), 120), s.getSurface(),
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
            ventana = new Presentation(getCarContext(), pantalla.getDisplay(),
                    android.R.style.Theme_Material_NoActionBar_Fullscreen);
            web = new WebView(ventana.getContext());
            web.setBackgroundColor(Color.rgb(44, 28, 18));
            web.getSettings().setJavaScriptEnabled(true);
            web.getSettings().setDomStorageEnabled(true);
            web.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView v, String url) {
                    lista = true;
                    margen();
                }
            });
            ventana.setContentView(web);
            ventana.show();
            web.loadUrl("file:///android_asset/marcador.html#auto");
        } catch (RuntimeException e) {
            Log.e(TAG, "No se puede dibujar en la pantalla del coche", e);
            cerrar();
        }
    }

    @Override
    public void onStableAreaChanged(@NonNull Rect r) {
        zona = new Rect(r);
        margen();
    }

    @Override
    public void onSurfaceDestroyed(@NonNull SurfaceContainer s) {
        cerrar();
    }

    /** Deja libre el hueco que ocupan los botones de Android Auto. */
    private void margen() {
        if (zona == null || zona.isEmpty() || ancho == 0) return;
        js(String.format(Locale.US, "window.margen&&margen(%.4f,%.4f,%.4f,%.4f)",
                Math.max(0, zona.left) / (float) ancho, Math.max(0, zona.top) / (float) alto,
                Math.max(0, ancho - zona.right) / (float) ancho, Math.max(0, alto - zona.bottom) / (float) alto));
    }

    private void js(String codigo) {
        if (web != null && lista) web.evaluateJavascript(codigo, null);
    }

    private void cerrar() {
        lista = false;
        if (ventana != null) {
            try {
                ventana.dismiss();
            } catch (RuntimeException e) {
                Log.w(TAG, "Ventana ya cerrada", e);
            }
            ventana = null;
        }
        if (web != null) {
            web.destroy();
            web = null;
        }
        if (pantalla != null) {
            pantalla.release();
            pantalla = null;
        }
    }
}
