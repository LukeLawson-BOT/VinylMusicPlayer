package com.poupa.vinylmusicplayer;

import com.poupa.vinylmusicplayer.discog.PrimaryArtist;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class PrimaryArtistTest {
    @Test public void keepsOriginalCredits() {
        List<String> credits = Arrays.asList("Eminem", "Rihanna", "Various Artists");
        assertEquals("Eminem", PrimaryArtist.first(credits));
        assertEquals(Arrays.asList("Eminem", "Rihanna", "Various Artists"), credits);
        assertEquals("Rihanna", PrimaryArtist.first(Arrays.asList("Rihanna", "Eminem")));
    }

    @Test public void combinedCredits() {
        for (String separator : new String[]{", ", ";", "/", " & ", " and ", " feat. ", " ft ", " (feat. "}) {
            assertEquals("Eminem", PrimaryArtist.first(Arrays.asList("Eminem" + separator + "Rihanna")));
        }
    }

    @Test public void fallbackAndPunctuation() {
        assertEquals("AC/DC", PrimaryArtist.first(Arrays.asList(" ", "AC/DC")));
        assertEquals("2Pac", PrimaryArtist.first(Arrays.asList("2Pac/Dr. Dre")));
        assertEquals("A$AP Rocky", PrimaryArtist.first(Arrays.asList("A$AP Rocky")));
        assertEquals("", PrimaryArtist.first(Arrays.asList("")));
    }
}
