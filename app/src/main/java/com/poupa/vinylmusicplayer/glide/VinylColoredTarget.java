package com.poupa.vinylmusicplayer.glide;

import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.request.transition.Transition;
import com.kabouzeid.appthemehelper.util.ATHUtil;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.glide.palette.BitmapPaletteTarget;
import com.poupa.vinylmusicplayer.glide.palette.BitmapPaletteWrapper;
import com.poupa.vinylmusicplayer.util.VinylMusicPlayerColorUtil;

public abstract class VinylColoredTarget extends BitmapPaletteTarget {
    private final boolean dominant;

    public VinylColoredTarget(ImageView view) {
        this(view, false);
    }

    public VinylColoredTarget(ImageView view, boolean dominant) {
        super(view);
        this.dominant = dominant;
    }

    @Override
    public void onLoadFailed(@Nullable Drawable errorDrawable) {
        super.onLoadFailed(errorDrawable);
        onColorReady(getDefaultFooterColor());
    }

    @Override
    public void onResourceReady(@NonNull BitmapPaletteWrapper resource, Transition<? super BitmapPaletteWrapper> glideAnimation) {
        super.onResourceReady(resource, glideAnimation);
        int fallback = getDefaultFooterColor();
        onColorReady(dominant && resource.getPalette() != null
                ? resource.getPalette().getDominantColor(fallback)
                : VinylMusicPlayerColorUtil.getColor(resource.getPalette(), fallback));
    }

    protected int getDefaultFooterColor() {
        return ATHUtil.resolveColor(getView().getContext(), R.attr.defaultFooterColor);
    }

    protected int getAlbumArtistFooterColor() {
        return ATHUtil.resolveColor(getView().getContext(), R.attr.cardBackgroundColor);
    }

    public abstract void onColorReady(int color);
}
