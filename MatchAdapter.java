package com.bouge.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MatchAdapter extends RecyclerView.Adapter<MatchAdapter.VH> {

    public interface Listener {
        void onJoinToggle(Match m);
        void onCall(Match m);
        void onShare(Match m);
        void onMap(Match m);
        void onLongClick(Match m);
    }

    private List<Match> items = new ArrayList<>();
    private final String uid;
    private final Listener listener;

    public MatchAdapter(String uid, Listener listener) {
        this.uid = uid;
        this.listener = listener;
    }

    private double userLat = 0, userLng = 0;
    private boolean hasUserLocation = false;

    public void setUserLocation(boolean enabled, double lat, double lng) {
        hasUserLocation = enabled;
        userLat = lat;
        userLng = lng;
    }

    public void setItems(List<Match> list) {
        this.items = list;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_match, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Match m = items.get(position);
        h.title.setText(m.title + (m.pending ? "  ⏳ en attente de synchro" : ""));
        String dist = "";
        if (hasUserLocation && m.hasLocation()) {
            double km = LocationHelper.distanceKm(userLat, userLng, m.lat, m.lng);
            dist = km < 1 ? "\n📍 à " + Math.round(km * 1000) + " m" : String.format(java.util.Locale.US, "\n📍 à %.1f km", km);
        }
        h.info.setText(m.sport + " · " + m.place + " · " + m.dateTime + dist);
        int joined = m.players.size();
        h.progress.setMax(Math.max(m.maxPlayers, 1));
        h.progress.setProgress(joined);
        h.players.setText(joined + "/" + m.maxPlayers + " joueurs");

        boolean mine = m.hasPlayer(uid);
        boolean full = joined >= m.maxPlayers;
        h.join.setText(mine ? "Quitter" : (full ? "Complet" : "Rejoindre"));
        h.join.setEnabled(mine || !full);

        h.join.setOnClickListener(v -> listener.onJoinToggle(m));
        h.call.setOnClickListener(v -> listener.onCall(m));
        h.share.setOnClickListener(v -> listener.onShare(m));
        h.map.setOnClickListener(v -> listener.onMap(m));
        h.itemView.setOnLongClickListener(v -> {
            listener.onLongClick(m);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView title, info, players;
        ProgressBar progress;
        Button join, call, share, map;

        VH(@NonNull View v) {
            super(v);
            title = v.findViewById(R.id.tvTitle);
            info = v.findViewById(R.id.tvInfo);
            players = v.findViewById(R.id.tvPlayers);
            progress = v.findViewById(R.id.pbPlayers);
            join = v.findViewById(R.id.btnJoin);
            call = v.findViewById(R.id.btnCall);
            share = v.findViewById(R.id.btnShare);
            map = v.findViewById(R.id.btnMap);
        }
    }
}
