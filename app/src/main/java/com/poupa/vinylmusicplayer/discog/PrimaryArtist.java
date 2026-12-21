package com.poupa.vinylmusicplayer.discog;

import java.util.List;
import java.util.regex.Pattern;

/** Derive a browse key without changing the credits displayed or saved on the song. */
public final class PrimaryArtist {
    private PrimaryArtist() {}

    // ID3v2.3 can join repeated names with a slash. Preserve AC/DC as one name.
    private static final Pattern SEPARATOR = Pattern.compile(
            "(?i)\\s*[,;]\\s*|/(?!$)|\\s+(?:&|and|feat\\.?|ft\\.?|featuring)\\s+"
                    + "|\\s*[(\\[]\\s*(?:feat\\.?|ft\\.?|featuring)\\s+");

    public static String first(List<String> credits) {
        for (String credit : credits) {
            if (credit == null || credit.trim().isEmpty()) continue;
            String value = credit.trim();
            int start = value.regionMatches(true, 0, "AC/DC", 0, 5) ? 5 : 0;
            java.util.regex.Matcher separator = SEPARATOR.matcher(value);
            String name = separator.find(start) ? value.substring(0, separator.start()).trim() : value;
            if (!name.isEmpty()) return name;
        }
        return "";
    }
}
