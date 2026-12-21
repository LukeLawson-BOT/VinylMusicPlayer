package com.poupa.vinylmusicplayer;

import com.poupa.vinylmusicplayer.model.lyrics.AbsSynchronizedLyrics;
import com.poupa.vinylmusicplayer.model.lyrics.Lyrics;
import org.junit.Test;
import static org.junit.Assert.*;

public class LyricsTest {
    @Test public void angleTimesAndVoices() {
        String data = "v1: <00:10.150> example lyrics <00:10.721> etc\n"
                + "v2: <00:13.12>an<00:13.250>other <00:13.90>line";
        assertTrue(Lyrics.isSynchronized(data));
        AbsSynchronizedLyrics timed = (AbsSynchronizedLyrics) Lyrics.parse(null, data);
        assertEquals(2, timed.lineCount());
        assertEquals(10150, timed.startMillis(0));
        assertEquals(-1, timed.activeLine(10149));
        assertEquals(0, timed.activeLine(10721));
        assertEquals(1, timed.activeLine(13120));
        assertEquals("example lyrics etc\r\nanother line", timed.getText());
        assertEquals(data, timed.data);
    }

    @Test public void mixedLineAndWordTimes() {
        AbsSynchronizedLyrics timed = (AbsSynchronizedLyrics) Lyrics.parse(null,
                "[offset:100]\r\n[00:20.00][00:10.12]v1: <00:10.150>Hi <00:10.721>there\n"
                + "[00:14.2]Next line");
        assertEquals(3, timed.lineCount());
        assertEquals(10020, timed.startMillis(0));
        assertEquals(14100, timed.startMillis(1));
        assertEquals("Hi there", timed.textAt(2));
        assertEquals(2, timed.activeLine(19900));
    }

    @Test public void simultaneousVoices() {
        Lyrics lyrics = Lyrics.parse(null, "v1: <01:02.321>Hello\nv2: <01:02.321>World");
        assertEquals("Hello\nWorld", lyrics.getText());
    }

    @Test public void plainTextStaysIntact() {
        String plain = "v1: plain text <3\n[Verse] hello";
        assertFalse(Lyrics.isSynchronized(plain));
        assertEquals(plain, Lyrics.parse(null, plain).getText());
    }
}
