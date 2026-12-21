package com.poupa.vinylmusicplayer.ui.activities;

import com.poupa.vinylmusicplayer.util.PlaylistCover;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.loader.app.LoaderManager;
import androidx.loader.content.Loader;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.h6ah4i.android.widget.advrecyclerview.animator.GeneralItemAnimator;
import com.h6ah4i.android.widget.advrecyclerview.animator.RefactoredDefaultItemAnimator;
import com.h6ah4i.android.widget.advrecyclerview.draggable.RecyclerViewDragDropManager;
import com.h6ah4i.android.widget.advrecyclerview.utils.WrapperAdapterUtils;
import com.kabouzeid.appthemehelper.ThemeStore;
import com.kabouzeid.appthemehelper.util.ColorUtil;
import com.kabouzeid.appthemehelper.util.MaterialValueHelper;
import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.adapter.song.OrderablePlaylistSongAdapter;
import com.poupa.vinylmusicplayer.adapter.song.PlaylistSongAdapter;
import com.poupa.vinylmusicplayer.adapter.song.SongAdapter;
import com.poupa.vinylmusicplayer.databinding.ActivityPlaylistDetailBinding;
import com.poupa.vinylmusicplayer.databinding.SlidingMusicPanelLayoutBinding;
import com.poupa.vinylmusicplayer.helper.menu.MenuHelper;
import com.poupa.vinylmusicplayer.helper.menu.PlaylistMenuHelper;
import com.poupa.vinylmusicplayer.interfaces.LoaderIds;
import com.poupa.vinylmusicplayer.interfaces.PaletteColorHolder;
import com.poupa.vinylmusicplayer.misc.WrappedAsyncTaskLoader;
import com.poupa.vinylmusicplayer.model.AbsCustomPlaylist;
import com.poupa.vinylmusicplayer.model.Playlist;
import com.poupa.vinylmusicplayer.model.Song;
import com.poupa.vinylmusicplayer.model.smartplaylist.AbsSmartPlaylist;
import com.poupa.vinylmusicplayer.model.smartplaylist.LastAddedPlaylist;
import com.poupa.vinylmusicplayer.model.smartplaylist.NotRecentlyPlayedPlaylist;
import com.poupa.vinylmusicplayer.provider.StaticPlaylist;
import com.poupa.vinylmusicplayer.ui.activities.base.AbsSlidingMusicPanelActivity;
import com.poupa.vinylmusicplayer.util.PlaylistsUtil;
import com.poupa.vinylmusicplayer.util.PreferenceUtil;
import com.poupa.vinylmusicplayer.util.ViewUtil;

import java.util.ArrayList;
import java.util.List;

public class PlaylistDetailActivity
        extends AbsSlidingMusicPanelActivity
        implements
            LoaderManager.LoaderCallbacks<List<? extends Song>>
{

    private static final int LOADER_ID = LoaderIds.PLAYLIST_DETAIL_ACTIVITY;

    @NonNull
    public static final String EXTRA_PLAYLIST = "extra_playlist";

    private ActivityPlaylistDetailBinding layoutBinding;

    private Playlist playlist;
    private final androidx.activity.result.ActivityResultLauncher<String> picker =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                PlaylistCover.save(this, playlist.id, uri, saved -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (saved) refreshCover();
                    else android.widget.Toast.makeText(this, R.string.playlist_cover_error,
                            android.widget.Toast.LENGTH_SHORT).show();
                });
            });

    private SongAdapter adapter;

    private RecyclerView.Adapter wrappedAdapter;
    private RecyclerViewDragDropManager recyclerViewDragDropManager;

    @Override
    protected void onCreate(final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setDrawUnderStatusbar();

        setStatusbarColorAuto();
        setNavigationbarColorAuto();
        setTaskDescriptionColorAuto();

        playlist = getIntent().getExtras().getParcelable(EXTRA_PLAYLIST);

        setUpRecyclerView();

        setUpToolbar();
        setUpCover();

        LoaderManager.getInstance(this).initLoader(LOADER_ID, null, this);
    }

    @Override
    protected View createContentView() {
        final SlidingMusicPanelLayoutBinding slidingPanelBinding = createSlidingMusicPanel();
        layoutBinding = ActivityPlaylistDetailBinding.inflate(
                getLayoutInflater(),
                slidingPanelBinding.contentContainer,
                true);

        return slidingPanelBinding.getRoot();
    }

    private void setUpRecyclerView() {
        ViewUtil.setUpFastScrollRecyclerViewColor(
                this,
                layoutBinding.recyclerView,
                ThemeStore.accentColor(this));
        layoutBinding.recyclerView.setLayoutManager(new LinearLayoutManager(this));
        final PaletteColorHolder holder = new PaletteColorHolder() {
            @Override
            @ColorInt
            public int getPaletteColor() {return ThemeStore.primaryColor(PlaylistDetailActivity.this);}
        };
        if (playlist instanceof AbsCustomPlaylist) {
            adapter = new PlaylistSongAdapter(this, new ArrayList<>(), false, holder);
            layoutBinding.recyclerView.setAdapter(adapter);
        } else {
            recyclerViewDragDropManager = new RecyclerViewDragDropManager();
            final GeneralItemAnimator animator = new RefactoredDefaultItemAnimator();
            adapter = new OrderablePlaylistSongAdapter(
                    this,
                    playlist.id,
                    new ArrayList<>(),
                    false,
                    holder,
                    (fromPosition, toPosition) -> {
                        if (PlaylistsUtil.moveItem(playlist.id, fromPosition, toPosition)) {
                            final List<Song> dataSet = (List<Song>)adapter.getDataSet();
                            final Song song = dataSet.remove(fromPosition);
                            dataSet.add(toPosition, song);
                            adapter.notifyItemMoved(fromPosition + 1, toPosition + 1);
                            if (Math.min(fromPosition, toPosition) < 4) refreshCover();
                        }
                    });
            wrappedAdapter = recyclerViewDragDropManager.createWrappedAdapter(adapter);

            layoutBinding.recyclerView.setAdapter(wrappedAdapter);
            layoutBinding.recyclerView.setItemAnimator(animator);

            recyclerViewDragDropManager.attachRecyclerView(layoutBinding.recyclerView);
        }

        adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override
            public void onChanged() {
                super.onChanged();
                checkIsEmpty();
            }
        });
    }

    private void setUpCover() {
        var cover = layoutBinding.playlistCover;
        int height = getResources().getDisplayMetrics().heightPixels;
        int width = getResources().getDisplayMetrics().widthPixels;
        int size = Math.min(cover.getLayoutParams().width, Math.min(height / 3, width * 2 / 3));
        cover.getLayoutParams().height = size;
        cover.getLayoutParams().width = size;
        cover.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(this)
                .setItems(new String[]{getString(R.string.choose_playlist_cover),
                        getString(R.string.reset_playlist_cover)}, (dialog, choice) -> {
                    if (choice == 0) picker.launch("image/*");
                    else {
                        PlaylistCover.remove(this, playlist.id);
                        refreshCover();
                    }
                }).show());
        layoutBinding.coverBar.addOnOffsetChangedListener(
                (com.google.android.material.appbar.AppBarLayout.OnOffsetChangedListener) (bar, offset) -> {
                    float visible = 1f + offset / (float) Math.max(1, bar.getTotalScrollRange());
                    cover.setScaleX(visible);
                    cover.setScaleY(visible);
                    cover.setTranslationY(-offset / 2f);
                    cover.setAlpha(Math.min(1f, 3f * visible));
                    if (layoutBinding.playlistPage.getBackground() != null) {
                        layoutBinding.playlistPage.getBackground().setAlpha((int) (255 * visible));
                    }
                });
    }

    private void refreshCover() {
        int fallback = playlist instanceof AbsSmartPlaylist smart ? smart.iconRes
                : com.poupa.vinylmusicplayer.util.MusicUtil.isFavoritePlaylist(this, playlist)
                ? R.drawable.ic_favorite_white_24dp : R.drawable.ic_queue_music_white_24dp;
        PlaylistCover.bind(layoutBinding.playlistCover, playlist, adapter.getDataSet(), fallback, color -> {
            int surface = com.kabouzeid.appthemehelper.util.ATHUtil.resolveColor(
                    this, android.R.attr.colorBackground);
            float[] hsv = new float[3];
            android.graphics.Color.colorToHSV(color, hsv);
            hsv[1] = Math.min(1f, hsv[1] * 1.25f);
            hsv[2] = Math.min(0.78f, hsv[2] * 1.18f);
            int top = androidx.core.graphics.ColorUtils.blendARGB(
                    surface, android.graphics.Color.HSVToColor(hsv), 0.72f);
            int middle = androidx.core.graphics.ColorUtils.blendARGB(surface, top, 0.62f);
            var gradient = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{top, middle, surface, surface, surface});
            gradient.setAlpha((int) (255 * layoutBinding.playlistCover.getScaleX()));
            layoutBinding.playlistPage.setBackground(gradient);
        });
    }

    private void setUpToolbar() {
        layoutBinding.toolbar.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        setSupportActionBar(layoutBinding.toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        setToolbarTitle(null);
        layoutBinding.title.setText(playlist.name);
        layoutBinding.title.setTextColor(MaterialValueHelper.getPrimaryTextColor(this, ColorUtil.isColorLight(ThemeStore.primaryColor(this))));
    }

    private void setToolbarTitle(final String title) {
        getSupportActionBar().setTitle(title);
    }

    @Override
    public boolean onCreateOptionsMenu(final Menu menu) {
        if (playlist instanceof AbsSmartPlaylist smartPlaylist) {
            getMenuInflater().inflate(R.menu.menu_item_smart_playlist, menu);
            PlaylistMenuHelper.hideShowSmartPlaylistMenuItems(menu, smartPlaylist);
        } else {
            getMenuInflater().inflate(R.menu.menu_item_playlist, menu);
        }

        menu.findItem(R.id.action_play).setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        menu.findItem(R.id.action_shuffle_playlist).setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        menu.add(R.string.choose_playlist_cover).setOnMenuItemClickListener(item -> {
            picker.launch("image/*");
            return true;
        });
        MenuHelper.decorateDestructiveItems(menu, this);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull final MenuItem item) {
        final int id = item.getItemId();
        if (id == android.R.id.home) {
            onBackPressed();
            return true;
        } else if (id == R.id.action_song_sort_group_by_album) {
            item.setChecked(!item.isChecked()); // toggle
            if (playlist instanceof NotRecentlyPlayedPlaylist) {
                PreferenceUtil.getInstance().setNotRecentlyPlayedSortOrder(item.isChecked() ? PreferenceUtil.ALBUM_SORT_ORDER : PreferenceUtil.SONG_SORT_ORDER);
            } else if (playlist instanceof LastAddedPlaylist) {
                PreferenceUtil.getInstance().setLastAddedSortOrder(item.isChecked() ? PreferenceUtil.ALBUM_SORT_ORDER : PreferenceUtil.SONG_SORT_ORDER);
            }
            reload();
        }
        return PlaylistMenuHelper.handleMenuClick(this, playlist, item);
    }

    @Override
    public void onBackPressed() {
        layoutBinding.recyclerView.stopScroll();
        super.onBackPressed();
    }

    @Override
    public void onMediaStoreChanged() {
        super.onMediaStoreChanged();

        if (!(playlist instanceof AbsCustomPlaylist)) {
            final StaticPlaylist existingPlaylist = StaticPlaylist.getPlaylist(playlist.id);

            // Playlist deleted
            if (existingPlaylist == null) {
                finish();
                return;
            }

            // Playlist renamed
            if (!TextUtils.equals(existingPlaylist.getName(), playlist.name)) {
                playlist = existingPlaylist.asPlaylist();
                setToolbarTitle(playlist.name);
            }

            // Playlist changed (song added/removed)
            reload();
        }
    }

    @Override
    public void onPlayingMetaChanged() {
        super.onPlayingMetaChanged();

        // give the adapter a chance to update the decoration
        adapter.notifyDataSetChanged();
    }

    @Override
    public void onPlayStateChanged() {
        super.onPlayStateChanged();

        // give the adapter a chance to update the decoration
        adapter.notifyDataSetChanged();
    }

    void checkIsEmpty() {
        layoutBinding.empty.setVisibility(
                adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE
        );
    }

    @Override
    public void onPause() {
        if (recyclerViewDragDropManager != null) {
            recyclerViewDragDropManager.cancelDrag();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (recyclerViewDragDropManager != null) {
            recyclerViewDragDropManager.release();
            recyclerViewDragDropManager = null;
        }

        layoutBinding.recyclerView.setItemAnimator(null);
        layoutBinding.recyclerView.setAdapter(null);

        if (wrappedAdapter != null) {
            WrapperAdapterUtils.releaseAll(wrappedAdapter);
            wrappedAdapter = null;
        }
        adapter = null;

        super.onDestroy();
    }

    @Override
    @NonNull
    public Loader<List<? extends Song>> onCreateLoader(int id, final Bundle args) {
        return new AsyncPlaylistSongLoader(this, playlist);
    }

    @Override
    public void onLoadFinished(@NonNull final Loader<List<? extends Song>> loader, final List<? extends Song> data) {
        if (adapter != null) {
            adapter.swapDataSet(data);
            refreshCover();
        }
    }

    @Override
    public void onLoaderReset(@NonNull final Loader<List<? extends Song>> loader) {
        if (adapter != null) {
            adapter.swapDataSet(new ArrayList<>());
        }
    }

    @Override
    protected void reload() {
        LoaderManager.getInstance(this).restartLoader(LOADER_ID, null, this);
    }

    private static class AsyncPlaylistSongLoader extends WrappedAsyncTaskLoader<List<? extends Song>> {
        private final Playlist playlist;

        AsyncPlaylistSongLoader(final Context context, final Playlist playlist) {
            super(context);
            this.playlist = playlist;
        }

        @NonNull
        @Override
        public List<? extends Song> loadInBackground() {
            return playlist.getSongs(getContext());
        }
    }
}
