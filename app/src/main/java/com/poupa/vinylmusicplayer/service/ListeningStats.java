package com.poupa.vinylmusicplayer.service;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import androidx.appcompat.app.AlertDialog;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.model.Song;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** A row represents a playback attempt, including very short skips. */
public final class ListeningStats {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static Store store;
    private static synchronized Store database(Context context) {
        if (store == null) store = new Store(context.getApplicationContext());
        return store;
    }

    private static final class Store extends SQLiteOpenHelper {
        Store(Context context) { super(context, "listening.db", null, 1); }
        @Override public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE plays (session TEXT PRIMARY KEY, track INTEGER, title TEXT, " +
                    "artist TEXT, album TEXT, started INTEGER, listened INTEGER, position INTEGER, " +
                    "duration INTEGER, seeks INTEGER, outcome TEXT)");
            db.execSQL("CREATE INDEX track_history ON plays(track,started)");
        }
        @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {}
    }

    private final Store db;
    private Session current, tail;
    private long checkpoint;

    ListeningStats(Context context) { db = database(context); }

    private final class Session {
        final ContentValues values = new ContentValues();
        long resumed = -1;
        long heard;
        int seeks;

        Session(Song song) {
            values.put("session", UUID.randomUUID().toString());
            values.put("track", song.id);
            values.put("title", song.getTitle());
            values.put("artist", TextUtils.join(", ", song.getArtistNames()));
            values.put("album", song.albumName);
            values.put("duration", song.duration);
            values.put("started", System.currentTimeMillis());
        }

        void resume() {
            if (resumed < 0) resumed = SystemClock.elapsedRealtime();
        }

        void save(String outcome, int position, boolean stop) {
            long now = SystemClock.elapsedRealtime();
            if (resumed >= 0) {
                heard += now - resumed;
                resumed = stop ? -1 : now;
            }
            values.put("listened", heard);
            if (outcome.equals("completed")) values.put("position", values.getAsLong("duration"));
            else if (position >= 0) values.put("position", position);
            values.put("seeks", seeks);
            values.put("outcome", outcome);
            ContentValues snapshot = new ContentValues(values);
            IO.execute(() -> db.getWritableDatabase().replace("plays", null, snapshot));
        }
    }

    void start(Song song, int position) {
        if (song.id == Song.EMPTY_SONG.id) return;
        if (current == null) current = new Session(song);
        current.resume();
        if (tail != null) tail.resume();
        current.save("started", position, false);
        checkpoint = SystemClock.elapsedRealtime();
    }

    void pause(int position) {
        if (current != null) current.save("paused", position, true);
        if (tail != null) tail.save("paused", -1, true);
    }

    void checkpoint(int position) {
        long now = SystemClock.elapsedRealtime();
        if (now - checkpoint < 5000) return;
        checkpoint = now;
        if (current != null) current.save("started", position, false);
    }

    void seek() {
        if (current != null) current.seeks++;
        endTail(false);
    }

    void overlap(int position) {
        tail = current;
        current = null;
        if (tail != null) tail.save("fading", position, false);
    }

    void endTail(boolean completed) {
        if (tail != null) tail.save(completed ? "completed" : "interrupted", -1, true);
        tail = null;
    }

    void finish(String outcome, int position) {
        if (current != null) current.save(outcome, position, true);
        current = null;
        endTail(false);
    }

    public static void show(Activity activity) {
        showRows(activity, null, activity.getString(R.string.stats_title));
    }

    private static void showRows(Activity activity, Long track, String title) {
        Store source = database(activity);
        IO.execute(() -> {
            ArrayList<String> labels = new ArrayList<>();
            ArrayList<Long> ids = new ArrayList<>();
            SQLiteDatabase db = source.getReadableDatabase();
            String sql = track == null
                    ? "SELECT track,title,artist,count(*),sum(listened),sum(outcome='skipped')," +
                      "sum(outcome='completed'),max(started) FROM plays GROUP BY track ORDER BY sum(listened) DESC"
                    : "SELECT started,listened,outcome,position,seeks FROM plays WHERE track=? ORDER BY started DESC";
            DateFormat date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT);
            try (Cursor c = db.rawQuery(sql, track == null ? null : new String[]{track.toString()})) {
                while (c.moveToNext()) {
                    if (track == null) {
                        ids.add(c.getLong(0));
                        labels.add(String.format(Locale.getDefault(),
                                "%s · %s%n%s listened · Plays %d%nSkips %d · Completed %d%nLast played %s",
                                c.getString(1), c.getString(2), time(c.getLong(4)), c.getInt(3),
                                c.getInt(5), c.getInt(6), date.format(new Date(c.getLong(7)))));
                    } else {
                        labels.add(String.format(Locale.getDefault(), "%s · %s%n%s listened · Seeks %d%nPosition %s",
                                date.format(new Date(c.getLong(0))), c.getString(2),
                                time(c.getLong(1)), c.getInt(4), time(c.getLong(3))));
                    }
                }
            }
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                AlertDialog.Builder dialog = new AlertDialog.Builder(activity).setTitle(title)
                        .setPositiveButton(android.R.string.ok, null);
                if (labels.isEmpty()) dialog.setMessage(R.string.stats_empty);
                else {
                    ListView list = new ListView(activity);
                    list.setAdapter(new ArrayAdapter<>(activity, R.layout.listening_stat, labels));
                    if (track == null) list.setOnItemClickListener((parent, view, index, id) ->
                            showRows(activity, ids.get(index), labels.get(index).split("\n")[0]));
                    dialog.setView(list);
                }
                dialog.show();
            });
        });
    }

    private static String time(long millis) {
        return DateUtils.formatElapsedTime(millis / 1000);
    }
}
