package com.poupa.vinylmusicplayer.util;

import android.util.Log;

import androidx.annotation.Nullable;

import com.poupa.vinylmusicplayer.BuildConfig;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** App logging that also keeps a small in-memory history in debug builds. */
public final class DebugLog {
    private static final int CAPACITY = 1000;
    private static final ArrayDeque<String> entries = new ArrayDeque<>(CAPACITY);
    private static final SimpleDateFormat timestamp = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);

    private DebugLog() {}

    public static int v(String tag, String message) { return write(Log.VERBOSE, tag, message, null); }
    public static int d(String tag, String message) { return write(Log.DEBUG, tag, message, null); }
    public static int i(String tag, String message) { return write(Log.INFO, tag, message, null); }
    public static int w(String tag, String message) { return write(Log.WARN, tag, message, null); }
    public static int w(String tag, String message, Throwable error) { return write(Log.WARN, tag, message, error); }
    public static int e(String tag, String message) { return write(Log.ERROR, tag, message, null); }
    public static int e(String tag, String message, Throwable error) { return write(Log.ERROR, tag, message, error); }

    private static int write(int priority, String tag, String message, @Nullable Throwable error) {
        final int result;
        switch (priority) {
            case Log.VERBOSE: result = error == null ? Log.v(tag, message) : Log.v(tag, message, error); break;
            case Log.DEBUG: result = error == null ? Log.d(tag, message) : Log.d(tag, message, error); break;
            case Log.INFO: result = error == null ? Log.i(tag, message) : Log.i(tag, message, error); break;
            case Log.WARN: result = error == null ? Log.w(tag, message) : Log.w(tag, message, error); break;
            default: result = error == null ? Log.e(tag, message) : Log.e(tag, message, error); break;
        }
        if (BuildConfig.DEBUG) {
            synchronized (entries) {
                final StringBuilder entry = new StringBuilder()
                        .append(timestamp.format(new Date()))
                        .append(" ").append(priorityName(priority))
                        .append("/").append(tag).append(": ").append(message == null ? "" : message);
                if (error != null) entry.append('\n').append(Log.getStackTraceString(error));
                if (entries.size() == CAPACITY) entries.removeFirst();
                entries.addLast(entry.toString());
            }
        }
        return result;
    }

    public static List<String> snapshot() {
        synchronized (entries) { return new ArrayList<>(entries); }
    }

    public static void clear() {
        synchronized (entries) { entries.clear(); }
    }

    private static String priorityName(int priority) {
        switch (priority) {
            case Log.VERBOSE: return "V";
            case Log.DEBUG: return "D";
            case Log.INFO: return "I";
            case Log.WARN: return "W";
            default: return "E";
        }
    }
}
