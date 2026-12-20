package com.bouge.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/** Stockage local SQLite : cache des matchs + historique des défis. */
public class DBHelper extends SQLiteOpenHelper {

    public DBHelper(Context c) {
        super(c, "bouge.db", null, 2);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE matches (id TEXT PRIMARY KEY, title TEXT, sport TEXT, place TEXT, "
                + "dateTime TEXT, maxPlayers INTEGER, players TEXT, organizerId TEXT, phone TEXT, pending INTEGER, lat REAL, lng REAL)");
        db.execSQL("CREATE TABLE defi_log (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, xp INTEGER, ts INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int o, int n) {
        db.execSQL("DROP TABLE IF EXISTS matches");
        db.execSQL("DROP TABLE IF EXISTS defi_log");
        onCreate(db);
    }

    public void upsertMatch(Match m) {
        ContentValues cv = new ContentValues();
        cv.put("id", m.id);
        cv.put("title", m.title);
        cv.put("sport", m.sport);
        cv.put("place", m.place);
        cv.put("dateTime", m.dateTime);
        cv.put("maxPlayers", m.maxPlayers);
        cv.put("players", android.text.TextUtils.join(",", m.players));
        cv.put("organizerId", m.organizerId);
        cv.put("phone", m.phone);
        cv.put("pending", m.pending ? 1 : 0);
        cv.put("lat", m.lat);
        cv.put("lng", m.lng);
        getWritableDatabase().insertWithOnConflict("matches", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void deleteMatch(String id) {
        getWritableDatabase().delete("matches", "id=?", new String[]{id});
    }

    /** sport == null -> tous les sports. Trié par date croissante. */
    public List<Match> getMatches(String sport) {
        List<Match> list = new ArrayList<>();
        Cursor c = getReadableDatabase().query("matches", null,
                sport == null ? null : "sport=?", sport == null ? null : new String[]{sport},
                null, null, "dateTime ASC");
        while (c.moveToNext()) {
            Match m = new Match();
            m.id = c.getString(c.getColumnIndexOrThrow("id"));
            m.title = c.getString(c.getColumnIndexOrThrow("title"));
            m.sport = c.getString(c.getColumnIndexOrThrow("sport"));
            m.place = c.getString(c.getColumnIndexOrThrow("place"));
            m.dateTime = c.getString(c.getColumnIndexOrThrow("dateTime"));
            m.maxPlayers = c.getInt(c.getColumnIndexOrThrow("maxPlayers"));
            m.organizerId = c.getString(c.getColumnIndexOrThrow("organizerId"));
            m.phone = c.getString(c.getColumnIndexOrThrow("phone"));
            m.pending = c.getInt(c.getColumnIndexOrThrow("pending")) == 1;
            m.lat = c.getDouble(c.getColumnIndexOrThrow("lat"));
            m.lng = c.getDouble(c.getColumnIndexOrThrow("lng"));
            String p = c.getString(c.getColumnIndexOrThrow("players"));
            if (p != null && !p.isEmpty()) m.players = new ArrayList<>(Arrays.asList(p.split(",")));
            list.add(m);
        }
        c.close();
        return list;
    }

    public void addDefi(String name, int xp) {
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("xp", xp);
        cv.put("ts", System.currentTimeMillis());
        getWritableDatabase().insert("defi_log", null, cv);
    }

    public int countToday() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM defi_log WHERE ts >= ?",
                new String[]{String.valueOf(cal.getTimeInMillis())});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }
}
