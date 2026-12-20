package com.bouge.app;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }

        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setOnItemSelectedListener(item -> {
            Fragment f;
            int id = item.getItemId();
            if (id == R.id.nav_defi) f = new DefiFragment();
            else if (id == R.id.nav_profile) f = new ProfileFragment();
            else f = new MatchesFragment();
            getSupportFragmentManager().beginTransaction().replace(R.id.container, f).commit();
            return true;
        });

        // On charge le rôle depuis Firestore (ou le cache) avant d'afficher le premier écran
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) return;
        SharedPreferences prefs = getSharedPreferences("bouge", Context.MODE_PRIVATE);
        FirebaseFirestore.getInstance().collection("users").document(u.getUid()).get()
                .addOnCompleteListener(t -> {
                    if (t.isSuccessful() && t.getResult() != null && t.getResult().exists()) {
                        String role = t.getResult().getString("role");
                        String pseudo = t.getResult().getString("pseudo");
                        Long xp = t.getResult().getLong("xp");
                        prefs.edit().putString("role", role == null ? "JOUEUR" : role)
                                .putString("pseudo", pseudo == null ? "" : pseudo)
                                .putInt("xp", xp == null ? 0 : xp.intValue()).apply();
                    }
                    if (savedInstanceState == null) nav.setSelectedItemId(R.id.nav_match);
                });
    }
}
