package com.poupa.vinylmusicplayer.ui.activities;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.databinding.MusicDetailHeaderBinding;
import com.poupa.vinylmusicplayer.helper.MusicPlayerRemote;
import com.poupa.vinylmusicplayer.model.Song;

import java.util.List;
import java.util.function.Supplier;

final class MusicDetailHeader {
    static final int SURFACE = 0xff121212;
    final MusicDetailHeaderBinding views;
    private final TextView toolbarTitle;
    private final boolean artist;

    MusicDetailHeader(ViewGroup list, TextView toolbarTitle, boolean artist, Supplier<List<? extends Song>> songs) {
        this.toolbarTitle = toolbarTitle;
        this.artist = artist;
        views = MusicDetailHeaderBinding.inflate(LayoutInflater.from(list.getContext()), list, false);
        if (artist) {
            FrameLayout.LayoutParams image = (FrameLayout.LayoutParams) views.image.getLayoutParams();
            image.width = ViewGroup.LayoutParams.MATCH_PARENT;
            image.height = dp(268);
            image.setMargins(0, 0, 0, 0);
            ViewCompat.setElevation(views.image, 0);
            ViewCompat.setTransitionName(views.image, list.getResources().getString(R.string.transition_artist_image));
            views.shade.setVisibility(View.VISIBLE);
            views.artistText.setVisibility(View.GONE);
            views.heading.setTextSize(40);
            views.getRoot().removeView(views.heading);
            FrameLayout.LayoutParams title = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    android.view.Gravity.BOTTOM);
            title.setMargins(dp(20), dp(12), dp(20), dp(10));
            views.artwork.addView(views.heading, title);
        }
        views.playbackRow.play.setOnClickListener(v -> {
            List<? extends Song> tracks = songs.get();
            if (!tracks.isEmpty()) MusicPlayerRemote.openQueue(tracks, 0, true);
        });
        views.playbackRow.shuffle.setOnClickListener(v -> {
            List<? extends Song> tracks = songs.get();
            if (!tracks.isEmpty()) MusicPlayerRemote.openAndShuffleQueue(tracks, true);
        });
    }

    private int dp(int value) {
        return Math.round(value * toolbarTitle.getResources().getDisplayMetrics().density);
    }

    int applyColor(int color) {
        int top = ColorUtils.blendARGB(SURFACE, color, 0.53f);
        if (artist) {
            views.shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{top, top & 0x00ffffff, 0x44121212, SURFACE}));
        } else {
            views.getRoot().setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{top, ColorUtils.blendARGB(top, SURFACE, .55f), SURFACE, SURFACE}));
        }
        return top;
    }

    void updateScroll(boolean firstVisible) {
        int offset = -views.getRoot().getTop();
        float progress = firstVisible ? Math.max(0, Math.min(1, offset / (float) dp(230))) : 1;
        toolbarTitle.setAlpha(Math.max(0, progress * 5 - 4));
        if (!artist) {
            float scale = 1 - .25f * progress;
            views.image.setScaleX(scale);
            views.image.setScaleY(scale);
            views.image.setAlpha(1 - progress);
        }
    }

    // One header per screen. ConcatAdapter keeps song click and selection positions local.
    RecyclerView.Adapter<RecyclerView.ViewHolder> asAdapter() {
        return new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @Override public int getItemCount() { return 1; }

            @NonNull @Override public RecyclerView.ViewHolder onCreateViewHolder(
                    @NonNull ViewGroup parent, int type) {
                return new RecyclerView.ViewHolder(views.getRoot()) {};
            }

            @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {}
        };
    }
}
