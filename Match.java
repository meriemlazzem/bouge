package com.bouge.app;

import java.util.ArrayList;
import java.util.List;

public class Match {
    public String id, title, sport, place, dateTime, organizerId, phone;
    public int maxPlayers;
    public List<String> players = new ArrayList<>();
    public boolean pending; // true = pas encore synchronisé avec Firebase
    public double lat = 0, lng = 0; // 0,0 = pas de position GPS

    public boolean hasLocation() {
        return lat != 0 || lng != 0;
    }

    public boolean hasPlayer(String uid) {
        return players.contains(uid);
    }
}
