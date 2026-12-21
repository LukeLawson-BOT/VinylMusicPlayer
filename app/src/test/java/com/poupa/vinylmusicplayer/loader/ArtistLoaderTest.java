package com.poupa.vinylmusicplayer.loader;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.poupa.vinylmusicplayer.model.Artist;

import static org.junit.Assert.assertEquals;

public class ArtistLoaderTest {
    @Test
    public void splitCreditKeepsStandaloneArtist() {
        assertEquals(Collections.singletonList("Artist One"), ArtistLoader.splitCredit(" Artist One "));
    }

    @Test
    public void splitCreditSeparatesCommaAndFeat() {
        assertEquals(Arrays.asList("Artist One", "Artist Two", "Guest"),
                ArtistLoader.splitCredit("Artist One, Artist Two feat. Guest"));
    }

    @Test
    public void splitCreditHandlesFeaturingCaseAndWhitespace() {
        assertEquals(Arrays.asList("artist one", "Guest"),
                ArtistLoader.splitCredit(" artist one   FEATURING   Guest "));
    }

    @Test
    public void splitCreditIgnoresEmptyComponentsAndDuplicates() {
        assertEquals(Arrays.asList("Artist One", "Guest"),
                ArtistLoader.splitCredit("Artist One,, Artist One feat Guest"));
    }

    @Test
    public void matchingLeadingNameCollapsesToStandaloneArtistIgnoringCase() {
        final Map<String, Artist> artists = new HashMap<>();
        artists.put("artist one", new Artist(1, "Artist One"));
        assertEquals(Collections.singletonList("Artist One"),
                ArtistLoader.resolveDisplayNames(" artist one , Guest", artists));
    }

    @Test
    public void unmatchedCreditDisplaysEachParsedArtist() {
        final List<String> names = ArtistLoader.resolveDisplayNames("Artist One feat. Guest", Collections.emptyMap());
        assertEquals(Arrays.asList("Artist One", "Guest"), names);
    }
}
