package com.poupa.vinylmusicplayer.service;

import android.media.MediaPlayer;
import android.media.VolumeShaper;
import android.os.Build;

import androidx.annotation.RequiresApi;

/** Audio-clock ramps continue even while the app updates metadata or artwork. */
@RequiresApi(Build.VERSION_CODES.O)
final class NativeCrossfade {
    private final VolumeShaper incoming;
    private final VolumeShaper outgoing;

    NativeCrossfade(MediaPlayer current, MediaPlayer next, int duration) {
        // Android accepts up to 16 control points. Include the exact midpoint.
        float[] time = new float[15];
        float[] up = new float[time.length];
        float[] down = new float[time.length];
        for (int i = 0; i < time.length; i++) {
            time[i] = i / (float) (time.length - 1);
            up[i] = FadeEnvelope.gain(time[i]);
            down[i] = FadeEnvelope.gain(1 - time[i]);
        }
        VolumeShaper.Configuration.Builder builder = new VolumeShaper.Configuration.Builder()
                .setDuration(duration)
                .setInterpolatorType(VolumeShaper.Configuration.INTERPOLATOR_TYPE_LINEAR);
        outgoing = current.createVolumeShaper(builder.setCurve(time, down).build());
        try {
            incoming = next.createVolumeShaper(builder.setCurve(time, up).build());
        } catch (RuntimeException error) {
            outgoing.close();
            throw error;
        }
    }

    void play() {
        incoming.apply(VolumeShaper.Operation.PLAY);
        outgoing.apply(VolumeShaper.Operation.PLAY);
    }

    void close() {
        incoming.close();
        outgoing.close();
    }
}
