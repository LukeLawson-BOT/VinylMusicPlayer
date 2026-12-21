package com.poupa.vinylmusicplayer.service;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class FadeEnvelopeTest {
    @Test public void noSilentDipOrJump() {
        float previous = 0f;
        for (int step = 0; step <= 100; step++) {
            float t = step / 100f;
            float in = FadeEnvelope.gain(t), out = FadeEnvelope.gain(1 - t);
            assertTrue(in >= previous);
            assertEquals(1f, in * in + out * out, .0001f);
            previous = in;
        }
        assertEquals(0f, FadeEnvelope.gain(0), 0);
        assertEquals(1f, FadeEnvelope.gain(1), 0);
    }

    @Test public void respectsDurationAndShortTracks() {
        assertEquals(8000, FadeEnvelope.overlap(8000, 90000, 120000));
        assertEquals(2500, FadeEnvelope.overlap(8000, 5000, 120000));
        assertEquals(1000, FadeEnvelope.overlap(8000, 90000, 2000));
        assertEquals(0, FadeEnvelope.overlap(0, 90000, 120000));
    }
}
