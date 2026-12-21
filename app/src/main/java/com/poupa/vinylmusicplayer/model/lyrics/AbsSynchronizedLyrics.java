package com.poupa.vinylmusicplayer.model.lyrics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class AbsSynchronizedLyrics extends Lyrics {
    private static final int TIME_OFFSET_MS = 500; // time adjustment to display line before it actually starts

    protected final List<Integer> times = new ArrayList<>();
    protected final List<String> lines = new ArrayList<>();
    protected int offset = 0;

    public int lineCount() { return lines.size(); }

    public int startMillis(int index) { return Math.max(0, times.get(index) - offset); }

    public String textAt(int index) { return lines.get(index); }

    public int activeLine(int progress) {
        int position = Collections.binarySearch(times, progress + offset);
        return position >= 0 ? position : (~position) - 1;
    }

    public String getLine(int time) {
        if (lines.isEmpty()) return "";
        return textAt(Math.max(0, activeLine(time + TIME_OFFSET_MS)));
    }

    public boolean isSynchronized() {
        return true;
    }

    public boolean isValid() {
        parse(true);
        return valid;
    }

    @Override
    public String getText() {
        parse(false);

        if (valid) {
            StringBuilder sb = new StringBuilder();

            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                sb.append(line).append("\r\n");
            }

            return sb.toString().trim().replaceAll("(\r?\n){3,}", "\r\n\r\n");
        }

        return super.getText();
    }
}
