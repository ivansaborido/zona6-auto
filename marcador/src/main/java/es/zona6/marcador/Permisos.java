package es.zona6.marcador;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;

import java.util.ArrayList;
import java.util.List;

final class Permisos {
    static final String VELOCIDAD = "com.google.android.gms.permission.CAR_SPEED";
    static final String ENERGIA = "com.google.android.gms.permission.CAR_FUEL";

    private Permisos() {
    }

    static List<String> faltan(Context c) {
        List<String> r = new ArrayList<>();
        for (String p : new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION, VELOCIDAD, ENERGIA}) {
            if (c.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) r.add(p);
        }
        return r;
    }
}
