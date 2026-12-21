package com.poupa.vinylmusicplayer.model.lyrics;

import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

class SynchronizedLyricsLRC extends AbsSynchronizedLyrics {
    private static final String CLOCK = "(\\d{1,5}):([0-5]\\d)(?:[.:](\\d+))?";
    private static final Pattern LINE = Pattern.compile("\\[" + CLOCK + "\\]");
    private static final Pattern WORD = Pattern.compile("<" + CLOCK + ">");
    private static final Pattern VOICE = Pattern.compile("(?i)^\\s*(?:v\\d+|duet)\\s*:\\s*");
    private static final Pattern OFFSET = Pattern.compile("(?i)^\\[offset:\\s*([+-]?\\d{1,8})\\s*\\]$");

    private static int millis(Matcher match) {
        String fraction = match.group(3);
        int ms = fraction == null ? 0 : Integer.parseInt((fraction + "000").substring(0, 3));
        long time = Long.parseLong(match.group(1)) * 60000 + Integer.parseInt(match.group(2)) * 1000 + ms;
        return time > Integer.MAX_VALUE ? -1 : (int) time;
    }

    @Override public SynchronizedLyricsLRC parse(boolean check) {
        if (parsed || data == null || data.isEmpty()) return this;
        Map<Integer, String> ordered = new TreeMap<>();
        for (String raw : data.split("\\r\\n?|\\n")) {
            String line = raw.replace("\uFEFF", "").trim();
            Matcher adjustment = OFFSET.matcher(line);
            if (adjustment.matches()) {
                offset = Integer.parseInt(adjustment.group(1));
                continue;
            }

            line = VOICE.matcher(line).replaceFirst("");
            Matcher stamp = LINE.matcher(line);
            int end = 0;
            while (stamp.region(end, line.length()).lookingAt()) {
                end = stamp.end();
                while (end < line.length() && Character.isWhitespace(line.charAt(end))) end++;
            }
            String body = VOICE.matcher(line.substring(end)).replaceFirst("");
            Matcher word = WORD.matcher(body);
            if (end == 0 && !word.find()) continue;
            // Keep the original spacing between syllables and punctuation.
            String text = WORD.matcher(body).replaceAll("").trim().replaceAll("[ \\t]{2,}", " ");
            if (end > 0) {
                // Repeated square tags mark multiple performances of the same line.
                stamp.reset().region(0, end);
                while (stamp.find()) add(ordered, millis(stamp), text);
            } else {
                add(ordered, millis(word), text);
            }
            if (check && !ordered.isEmpty()) {
                valid = true;
                return this;
            }
        }
        times.addAll(ordered.keySet());
        lines.addAll(ordered.values());
        valid = !lines.isEmpty();
        parsed = true;
        return this;
    }

    private static void add(Map<Integer, String> ordered, int time, String text) {
        if (time < 0) return;
        String old = ordered.get(time);
        if (old == null || old.isEmpty()) ordered.put(time, text);
        else if (!text.isEmpty() && !old.equals(text)) ordered.put(time, old + "\n" + text);
    }
}
