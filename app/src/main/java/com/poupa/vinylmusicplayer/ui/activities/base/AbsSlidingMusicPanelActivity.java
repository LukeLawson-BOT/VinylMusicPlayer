package com.poupa.vinylmusicplayer.ui.activities.base;

import android.content.Intent;
import com.poupa.vinylmusicplayer.ui.activities.MainActivity;
import com.poupa.vinylmusicplayer.ui.activities.SearchActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;

import androidx.annotation.ColorInt;
import androidx.annotation.FloatRange;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.kabouzeid.appthemehelper.ThemeStore;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.databinding.SlidingMusicPanelLayoutBinding;
import com.poupa.vinylmusicplayer.discog.Discography;
import com.poupa.vinylmusicplayer.helper.MusicPlayerRemote;
import com.poupa.vinylmusicplayer.helper.WeakMethodReference;
import com.poupa.vinylmusicplayer.ui.fragments.player.AbsPlayerFragment;
import com.poupa.vinylmusicplayer.ui.fragments.player.MiniPlayerFragment;
import com.poupa.vinylmusicplayer.ui.fragments.player.card.CardPlayerFragment;
import com.poupa.vinylmusicplayer.util.ViewUtil;
import com.sothree.slidinguppanel.SlidingUpPanelLayout;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
public abstract class AbsSlidingMusicPanelActivity extends AbsMusicServiceActivity implements SlidingUpPanelLayout.PanelSlideListener, CardPlayerFragment.Callbacks {
    SlidingUpPanelLayout slidingUpPanelLayout;

    private int navigationbarColor;
    private int taskColor;
    private boolean lightStatusbar;
    @ColorInt protected int statusBarCollapsedColor;
    @ColorInt protected int statusBarExpandedColor;

    AbsPlayerFragment playerFragment;
    private MiniPlayerFragment miniPlayerFragment;

    private ValueAnimator navigationBarColorAnimator;
    private final ArgbEvaluator argbEvaluator = new ArgbEvaluator();

    private final WeakMethodReference<AbsSlidingMusicPanelActivity> onDiscographyChanged = new WeakMethodReference<>(this, AbsSlidingMusicPanelActivity::libraryChanged);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(createContentView());

        Fragment fragment = new com.poupa.vinylmusicplayer.ui.fragments.player.NowPlayingFragment();
        getSupportFragmentManager().beginTransaction().replace(R.id.player_fragment_container, fragment).commit();
        getSupportFragmentManager().executePendingTransactions();

        playerFragment = (AbsPlayerFragment) getSupportFragmentManager().findFragmentById(R.id.player_fragment_container);
        miniPlayerFragment = (MiniPlayerFragment) getSupportFragmentManager().findFragmentById(R.id.mini_player_fragment);

        //noinspection ConstantConditions
        miniPlayerFragment.getView().setOnClickListener(v -> { miniPlayerFragment.restoreLastSong(false); expandPanel(); });

        slidingUpPanelLayout.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                slidingUpPanelLayout.getViewTreeObserver().removeOnGlobalLayoutListener(this);

                switch (getPanelState()) {
                    case EXPANDED:
                        onPanelSlide(slidingUpPanelLayout, 1);
                        onPanelExpanded(slidingUpPanelLayout);
                        break;
                    case COLLAPSED:
                        onPanelCollapsed(slidingUpPanelLayout);
                        break;
                    default:
                        playerFragment.onHide();
                        break;
                }
            }
        });
        slidingUpPanelLayout.addPanelSlideListener(this);

        statusBarCollapsedColor = ThemeStore.primaryColor(this);
        statusBarExpandedColor = Color.TRANSPARENT;
    }

    @Override
    protected void onStart() {
        super.onStart();
        Discography.getInstance().addChangedListener(onDiscographyChanged);
    }

    @Override
    protected void onStop() {
        Discography.getInstance().removeChangedListener(onDiscographyChanged);
        super.onStop();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    public void setAntiDragView(View antiDragView) {
        slidingUpPanelLayout.setAntiDragView(antiDragView);
    }

    private BottomNavigationView navigation;
    protected static final String DESTINATION = "library_destination";

    public void markDestination(int id) {
        navigation.getMenu().findItem(id).setChecked(true);
    }

    protected View createContentView() {
        return createSlidingMusicPanel().getRoot();
    }

    protected void attachPage(View content) {
        android.view.ViewGroup container = findViewById(R.id.content_container);
        container.addView(content);
    }

    private void navigate(int id) {
        collapsePanel();
        if (id == R.id.nav_search && this instanceof SearchActivity) return;
        Intent intent = new Intent(this, id == R.id.nav_search ? SearchActivity.class : MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(DESTINATION, id);
        startActivity(intent);
    }

    private void libraryChanged() {
        reload();
        if (miniPlayerFragment != null && MusicPlayerRemote.getPlayingQueue().isEmpty()) {
            miniPlayerFragment.updateSongTitle();
            if (hasTrack()) hideBottomBar(false);
            else if (slidingUpPanelLayout.getPanelHeight() > 0) hideBottomBar(true);
        }
    }

    protected void reload() {}

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        if (hasTrack()) {
            slidingUpPanelLayout.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    slidingUpPanelLayout.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                    hideBottomBar(false);
                }
            });
        } // don't call hideBottomBar(true) here as it causes a bug with the SlidingUpPanelLayout
    }

    @Override
    public void onPlayingMetaChanged() {
        super.onPlayingMetaChanged();
        if (miniPlayerFragment != null && hasTrack()) hideBottomBar(false);
    }

    private boolean hasTrack() {
        return !MusicPlayerRemote.getPlayingQueue().isEmpty() ||
                miniPlayerFragment.displaySong().id != com.poupa.vinylmusicplayer.model.Song.EMPTY_SONG.id;
    }

    @Override
    public void onQueueChanged() {
        super.onQueueChanged();
        if (MusicPlayerRemote.getPlayingQueue().isEmpty()) collapsePanel();
        hideBottomBar(!hasTrack());
    }

    @Override
    public void onPanelSlide(View panel, @FloatRange(from = 0, to = 1) float slideOffset) {
        setMiniPlayerAlphaProgress(slideOffset);

        if (navigationBarColorAnimator != null) navigationBarColorAnimator.cancel();
        super.setNavigationbarColor((int) argbEvaluator.evaluate(
                slideOffset,
                navigationbarColor,
                playerFragment.getPaletteColor()
        ));

        // synchronize the color of status bar to that of the sliding panel's dimmed part animation
        super.setStatusbarColor((int) argbEvaluator.evaluate(
                slideOffset,
                statusBarCollapsedColor,
                slidingUpPanelLayout.getCoveredFadeColor()
        ));
    }

    @Override
    public void onPanelStateChanged(View panel, SlidingUpPanelLayout.PanelState previousState, SlidingUpPanelLayout.PanelState newState) {
        switch (newState) {
            case COLLAPSED:
                onPanelCollapsed(panel);
                break;
            case EXPANDED:
                onPanelExpanded(panel);
                break;
            case ANCHORED:
                collapsePanel(); // this fixes a bug where the panel would get stuck for some reason
                break;
        }
    }

    public void onPanelCollapsed(View panel) {
        // restore values
        setLightStatusbar(lightStatusbar);
        setTaskDescriptionColor(taskColor);
        setNavigationbarColor(navigationbarColor);
        setStatusbarColor(statusBarCollapsedColor);

        playerFragment.requireView().setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        playerFragment.setMenuVisibility(false);
        playerFragment.setUserVisibleHint(false);
        playerFragment.onHide();
    }

    public void onPanelExpanded(View panel) {
        miniPlayerFragment.restoreLastSong(false);
        // setting fragments values
        int playerFragmentColor = playerFragment.getPaletteColor();
        setLightStatusbar(false);
        setTaskDescriptionColor(playerFragmentColor);
        setNavigationbarColor(playerFragmentColor);
        setStatusbarColor(statusBarExpandedColor);

        playerFragment.requireView().setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        playerFragment.setMenuVisibility(true);
        playerFragment.setUserVisibleHint(true);
        playerFragment.onShow();
    }

    private void setMiniPlayerAlphaProgress(@FloatRange(from = 0, to = 1) float progress) {
        if (miniPlayerFragment.getView() == null) return;
        float alpha = 1 - progress;
        miniPlayerFragment.getView().setAlpha(alpha);
        // necessary to make the views below clickable
        miniPlayerFragment.getView().setVisibility(alpha == 0 ? View.GONE : View.VISIBLE);
    }

    public SlidingUpPanelLayout.PanelState getPanelState() {
        return slidingUpPanelLayout == null ? null : slidingUpPanelLayout.getPanelState();
    }

    public void collapsePanel() {
        slidingUpPanelLayout.setPanelState(SlidingUpPanelLayout.PanelState.COLLAPSED);
    }

    public void expandPanel() {
        slidingUpPanelLayout.setPanelState(SlidingUpPanelLayout.PanelState.EXPANDED);
    }

    public void hideBottomBar(final boolean hide) {
        if (hide) {
            slidingUpPanelLayout.setPanelHeight(0);
            collapsePanel();
        } else {
            slidingUpPanelLayout.setPanelHeight(getResources().getDimensionPixelSize(R.dimen.mini_player_height));
        }
    }

    @NonNull
    protected SlidingMusicPanelLayoutBinding createSlidingMusicPanel() {
        SlidingMusicPanelLayoutBinding binding = SlidingMusicPanelLayoutBinding.inflate(getLayoutInflater());
        slidingUpPanelLayout = binding.slidingLayout;
        navigation = binding.libraryNavigation;
        navigation.setSaveEnabled(false);
        markDestination(this instanceof SearchActivity ? R.id.nav_search
                : this instanceof com.poupa.vinylmusicplayer.ui.activities.PlaylistDetailActivity
                ? R.id.nav_playlists : R.id.nav_browse);
        navigation.setOnItemSelectedListener(item -> {
            navigate(item.getItemId());
            return false;
        });
        return binding;
    }

    @Override
    public void onBackPressed() {
        if (!handleBackPress())
            super.onBackPressed();
    }

    public boolean handleBackPress() {
        if (slidingUpPanelLayout.getPanelHeight() != 0 && playerFragment.onBackPressed())
            return true;
        if (getPanelState() == SlidingUpPanelLayout.PanelState.EXPANDED) {
            collapsePanel();
            return true;
        }
        return false;
    }

    @Override
    public void onPaletteColorChanged() {
        if (playerFragment != null && getPanelState() == SlidingUpPanelLayout.PanelState.EXPANDED) {
            int playerFragmentColor = playerFragment.getPaletteColor();
            super.setTaskDescriptionColor(playerFragmentColor);
            animateNavigationBarColor(playerFragmentColor);
        }
    }

    @Override
    public void setLightStatusbar(boolean enabled) {
        lightStatusbar = enabled;
        if (getPanelState() == SlidingUpPanelLayout.PanelState.COLLAPSED) {
            super.setLightStatusbar(enabled);
        }
    }

    @Override
    public void setNavigationbarColor(int color) {
        this.navigationbarColor = color;
        if (getPanelState() == SlidingUpPanelLayout.PanelState.COLLAPSED) {
            if (navigationBarColorAnimator != null) navigationBarColorAnimator.cancel();
            super.setNavigationbarColor(color);
        }
    }

    private void animateNavigationBarColor(int color) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            if (navigationBarColorAnimator != null) navigationBarColorAnimator.cancel();
            navigationBarColorAnimator = ValueAnimator
                    .ofArgb(getWindow().getNavigationBarColor(), color)
                    .setDuration(ViewUtil.VINYL_MUSIC_PLAYER_ANIM_TIME);
            navigationBarColorAnimator.setInterpolator(new PathInterpolator(0.4f, 0f, 1f, 1f));
            navigationBarColorAnimator.addUpdateListener(animation -> super.setNavigationbarColor((Integer) animation.getAnimatedValue()));
            navigationBarColorAnimator.start();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (navigationBarColorAnimator != null) navigationBarColorAnimator.cancel(); // just in case
    }

    @Override
    public void setTaskDescriptionColor(@ColorInt int color) {
        taskColor = color;
        if (getPanelState() == null || getPanelState() == SlidingUpPanelLayout.PanelState.COLLAPSED) {
            super.setTaskDescriptionColor(color);
        }
    }

}
