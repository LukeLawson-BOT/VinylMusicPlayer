package com.poupa.vinylmusicplayer.service;

/** Equal power for two independent sources. The endpoints are exact. */
final class FadeEnvelope {
    private FadeEnvelope() {}

    static float gain(float progress) {
        if (progress <= 0) return 0f;
        if (progress >= 1) return 1f;
        return (float) Math.sin(progress * Math.PI / 2);
    }

    static int overlap(int requested, int outgoing, int incoming) {
        return Math.max(0, Math.min(requested, Math.min(outgoing, incoming) / 2));
    }
}
