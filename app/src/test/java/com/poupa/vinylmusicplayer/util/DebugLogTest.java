package com.poupa.vinylmusicplayer.util;

import com.poupa.vinylmusicplayer.BuildConfig;

import org.junit.After;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DebugLogTest {
    @After public void clearLogs() { DebugLog.clear(); }

    @Test
    public void snapshotContainsFormattedAppLog() {
        DebugLog.i("TestTag", "attempted operation");
        List<String> entries = DebugLog.snapshot();
        if (!BuildConfig.DEBUG) {
            assertTrue(entries.isEmpty());
            return;
        }
        assertEquals(1, entries.size());
        assertTrue(entries.get(0).matches("\\d{2}:\\d{2}:\\d{2}\\.\\d{3} I/TestTag: attempted operation"));
    }

    @Test
    public void bufferDropsOldestEntryAtCapacity() {
        if (!BuildConfig.DEBUG) {
            DebugLog.d("Test", "release build does not retain logs");
            assertTrue(DebugLog.snapshot().isEmpty());
            return;
        }
        for (int i = 0; i < 1001; i++) DebugLog.d("Test", "entry " + i);
        List<String> entries = DebugLog.snapshot();
        assertEquals(1000, entries.size());
        assertTrue(entries.get(0).endsWith("entry 1"));
        assertTrue(entries.get(999).endsWith("entry 1000"));
    }

    @Test
    public void clearEmptiesBuffer() {
        DebugLog.w("Test", "warning");
        DebugLog.clear();
        assertTrue(DebugLog.snapshot().isEmpty());
    }
}
