package com.bouge.app;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class MatchesFragment extends Fragment {

    private DBHelper db;
    private MatchAdapter adapter;
    private TextView tvEmpty;
    private Spinner spFilter;
    private ListenerRegistration registration;
    private String uid, role;
    private Button btnNearby;
    private boolean nearby = false;
    private double userLat = 0, userLng = 0;

    private final ActivityResultLauncher<String> permLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) enableNearby();
                else Toast.makeText(requireContext(), "Permission GPS refusée", Toast.LENGTH_SHORT).show();
            });

    private void enableNearby() {
        btnNearby.setText("Recherche de ta position...");
        LocationHelper.fetch(requireContext(), new LocationHelper.Callback() {
            @Override
            public void onLocation(Location l) {
                if (!isAdded()) return;
                userLat = l.getLatitude();
                userLng = l.getLongitude();
                nearby = true;
                btnNearby.setText("📍 Près de moi : activé (toucher pour désactiver)");
                reload();
            }

            @Override
            public void onError(String msg) {
                if (!isAdded()) return;
                btnNearby.setText("📍 Matchs près de moi");
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        return inflater.inflate(R.layout.fragment_matches, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);
        Context ctx = requireContext();
        db = new DBHelper(ctx);
        uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        role = ctx.getSharedPreferences("bouge", Context.MODE_PRIVATE).getString("role", "JOUEUR");

        tvEmpty = v.findViewById(R.id.tvEmpty);
        spFilter = v.findViewById(R.id.spFilter);
        RecyclerView rv = v.findViewById(R.id.rvMatches);
        FloatingActionButton fab = v.findViewById(R.id.fabAdd);
        btnNearby = v.findViewById(R.id.btnNearby);
        btnNearby.setOnClickListener(x -> {
            if (nearby) {
                nearby = false;
                btnNearby.setText("📍 Matchs près de moi");
                reload();
            } else if (LocationHelper.hasPermission(ctx)) {
                enableNearby();
            } else {
                permLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
            }
        });

        // Filtre par sport
        List<String> filters = new ArrayList<>();
        filters.add("Tous les sports");
        filters.addAll(Arrays.asList(getResources().getStringArray(R.array.sports)));
        spFilter.setAdapter(new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_dropdown_item, filters));
        spFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                reload();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        adapter = new MatchAdapter(uid, new MatchAdapter.Listener() {
            @Override
            public void onJoinToggle(Match m) {
                toggleJoin(m);
            }

            @Override
            public void onCall(Match m) {
                // Intent implicite : appel
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + m.phone)));
            }

            @Override
            public void onShare(Match m) {
                // Intent implicite : partage (WhatsApp, SMS...)
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, "Viens jouer ! " + m.title + " (" + m.sport + ") à "
                        + m.place + " le " + m.dateTime + " — via BOUGE");
                startActivity(Intent.createChooser(i, "Inviter via"));
            }

            @Override
            public void onMap(Match m) {
                // Intent implicite : ouvrir la carte
                Uri geo = m.hasLocation()
                        ? Uri.parse("geo:" + m.lat + "," + m.lng + "?q=" + m.lat + "," + m.lng + "(" + Uri.encode(m.place) + ")")
                        : Uri.parse("geo:0,0?q=" + Uri.encode(m.place));
                Intent i = new Intent(Intent.ACTION_VIEW, geo);
                try {
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(ctx, "Aucune appli de carte", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onLongClick(Match m) {
                boolean canDelete = "ADMIN".equals(role) || uid.equals(m.organizerId);
                if (!canDelete) return;
                new AlertDialog.Builder(ctx)
                        .setTitle("Supprimer ce match ?")
                        .setMessage(m.title)
                        .setPositiveButton("Supprimer", (d, w) ->
                                FirebaseFirestore.getInstance().collection("matches").document(m.id).delete())
                        .setNegativeButton("Annuler", null)
                        .show();
            }
        });
        rv.setLayoutManager(new LinearLayoutManager(ctx));
        rv.setAdapter(adapter);

        // Seuls ORGANISATEUR et ADMIN peuvent créer un match
        boolean canCreate = "ORGANISATEUR".equals(role) || "ADMIN".equals(role);
        fab.setVisibility(canCreate ? View.VISIBLE : View.GONE);
        fab.setOnClickListener(x -> startActivity(new Intent(ctx, CreateMatchActivity.class)));

        reload(); // affichage immédiat depuis SQLite (même hors ligne)
    }

    @Override
    public void onStart() {
        super.onStart();
        // Synchro Firestore -> SQLite en temps réel
        registration = FirebaseFirestore.getInstance().collection("matches")
                .addSnapshotListener(MetadataChanges.INCLUDE, (snap, e) -> {
                    if (snap == null || !isAdded()) return;
                    for (DocumentChange ch : snap.getDocumentChanges()) {
                        if (ch.getType() == DocumentChange.Type.REMOVED) {
                            db.deleteMatch(ch.getDocument().getId());
                        } else {
                            db.upsertMatch(fromDoc(ch.getDocument()));
                        }
                    }
                    reload();
                });
    }

    @Override
    public void onStop() {
        super.onStop();
        if (registration != null) registration.remove();
    }

    private Match fromDoc(DocumentSnapshot d) {
        Match m = new Match();
        m.id = d.getId();
        m.title = d.getString("title");
        m.sport = d.getString("sport");
        m.place = d.getString("place");
        m.dateTime = d.getString("dateTime");
        m.organizerId = d.getString("organizerId");
        m.phone = d.getString("phone");
        Double la = d.getDouble("lat");
        Double ln = d.getDouble("lng");
        m.lat = la == null ? 0 : la;
        m.lng = ln == null ? 0 : ln;
        Long max = d.getLong("maxPlayers");
        m.maxPlayers = max == null ? 0 : max.intValue();
        Object p = d.get("players");
        if (p instanceof List) {
            for (Object o : (List<?>) p) m.players.add(String.valueOf(o));
        }
        m.pending = d.getMetadata().hasPendingWrites();
        return m;
    }

    private void reload() {
        if (db == null || adapter == null) return;
        int pos = spFilter.getSelectedItemPosition();
        String sport = pos <= 0 ? null : (String) spFilter.getSelectedItem();
        List<Match> list = db.getMatches(sport);
        adapter.setUserLocation(nearby, userLat, userLng);
        if (nearby) {
            // Tri par distance : les matchs sans position vont à la fin
            Collections.sort(list, (a, b) -> {
                double da = a.hasLocation() ? LocationHelper.distanceKm(userLat, userLng, a.lat, a.lng) : Double.MAX_VALUE;
                double dbb = b.hasLocation() ? LocationHelper.distanceKm(userLat, userLng, b.lat, b.lng) : Double.MAX_VALUE;
                return Double.compare(da, dbb);
            });
        }
        adapter.setItems(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void toggleJoin(Match m) {
        FirebaseFirestore.getInstance().collection("matches").document(m.id)
                .update("players", m.hasPlayer(uid) ? FieldValue.arrayRemove(uid) : FieldValue.arrayUnion(uid));
    }
}
