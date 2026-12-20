package com.bouge.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;

import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

/** Récupère la position GPS de l'utilisateur (Fused Location Provider). */
public class LocationHelper {

    public interface Callback {
        void onLocation(Location l);

        void onError(String msg);
    }

    public static boolean hasPermission(Context c) {
        return ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    public static void fetch(Context c, Callback cb) {
        if (!hasPermission(c)) {
            cb.onError("Permission de localisation refusée");
            return;
        }
        FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(c);
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(l -> {
                    if (l != null) {
                        cb.onLocation(l);
                    } else {
                        client.getLastLocation().addOnSuccessListener(last -> {
                            if (last != null) cb.onLocation(last);
                            else cb.onError("Position introuvable : active le GPS");
                        });
                    }
                })
                .addOnFailureListener(e -> cb.onError("Erreur GPS : " + e.getMessage()));
    }

    /** Distance en km entre deux points. */
    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        float[] r = new float[1];
        Location.distanceBetween(lat1, lng1, lat2, lng2, r);
        return r[0] / 1000.0;
    }
}
