package com.bouge.app;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.location.Location;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class CreateMatchActivity extends AppCompatActivity {

    private String date = null, time = null;
    private double lat = 0, lng = 0;
    private Button btnLocation;

    private final ActivityResultLauncher<String> permLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) fetchLocation();
                else Toast.makeText(this, "Permission GPS refusée", Toast.LENGTH_SHORT).show();
            });

    private void fetchLocation() {
        btnLocation.setText("Recherche de la position...");
        LocationHelper.fetch(this, new LocationHelper.Callback() {
            @Override
            public void onLocation(Location l) {
                lat = l.getLatitude();
                lng = l.getLongitude();
                btnLocation.setText(String.format(Locale.US, "📍 Position enregistrée (%.4f, %.4f)", lat, lng));
            }

            @Override
            public void onError(String msg) {
                btnLocation.setText("📍 Utiliser ma position GPS");
                Toast.makeText(CreateMatchActivity.this, msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_match);

        EditText etTitle = findViewById(R.id.etTitle);
        EditText etPlace = findViewById(R.id.etPlace);
        EditText etMax = findViewById(R.id.etMax);
        EditText etPhone = findViewById(R.id.etPhone);
        Spinner spSport = findViewById(R.id.spSport);
        Button btnDate = findViewById(R.id.btnDate);
        Button btnTime = findViewById(R.id.btnTime);
        Button btnCreate = findViewById(R.id.btnCreate);
        btnLocation = findViewById(R.id.btnLocation);
        btnLocation.setOnClickListener(v -> {
            if (LocationHelper.hasPermission(this)) fetchLocation();
            else permLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        });

        spSport.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.sports)))));

        Calendar now = Calendar.getInstance();
        btnDate.setOnClickListener(v -> new DatePickerDialog(this, (view, y, m, d) -> {
            date = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
            btnDate.setText("Date : " + date);
        }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show());

        btnTime.setOnClickListener(v -> new TimePickerDialog(this, (view, h, min) -> {
            time = String.format(Locale.US, "%02d:%02d", h, min);
            btnTime.setText("Heure : " + time);
        }, 19, 0, true).show());

        btnCreate.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String place = etPlace.getText().toString().trim();
            String maxStr = etMax.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();
            if (title.isEmpty() || place.isEmpty() || maxStr.isEmpty() || phone.isEmpty()
                    || date == null || time == null) {
                Toast.makeText(this, "Remplis tous les champs (date et heure incluses)", Toast.LENGTH_SHORT).show();
                return;
            }
            int max = Integer.parseInt(maxStr);
            if (max < 2) {
                Toast.makeText(this, "Minimum 2 joueurs", Toast.LENGTH_SHORT).show();
                return;
            }
            String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
            FirebaseFirestore fs = FirebaseFirestore.getInstance();
            String id = fs.collection("matches").document().getId();

            Match m = new Match();
            m.id = id;
            m.title = title;
            m.sport = (String) spSport.getSelectedItem();
            m.place = place;
            m.dateTime = date + " " + time;
            m.maxPlayers = max;
            m.organizerId = uid;
            m.phone = phone;
            m.players.add(uid);
            m.pending = true;
            m.lat = lat;
            m.lng = lng;
            new DBHelper(this).upsertMatch(m); // sauvegarde locale immédiate (SQLite)

            Map<String, Object> doc = new HashMap<>();
            doc.put("title", m.title);
            doc.put("sport", m.sport);
            doc.put("place", m.place);
            doc.put("dateTime", m.dateTime);
            doc.put("maxPlayers", (long) max);
            doc.put("organizerId", uid);
            doc.put("phone", phone);
            doc.put("lat", lat);
            doc.put("lng", lng);
            doc.put("players", new ArrayList<>(m.players));
            fs.collection("matches").document(id).set(doc); // envoi vers Firebase (mis en file si hors ligne)

            Toast.makeText(this, "Match publié !", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
