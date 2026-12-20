package com.poupa.vinylmusicplayer.ui.fragments.player;

import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.glide.GlideApp;
import com.poupa.vinylmusicplayer.glide.VinylGlideExtension;
import com.poupa.vinylmusicplayer.helper.MusicPlayerRemote;
import com.poupa.vinylmusicplayer.misc.queue.IndexedSong;

import java.util.ArrayList;
import java.util.List;

final class UpcomingAdapter extends RecyclerView.Adapter<UpcomingAdapter.Holder> {
    private final RecyclerView view;
    private final List<Object> rows = new ArrayList<>();
    private List<IndexedSong> snapshot;
    private final ItemTouchHelper gestures = new ItemTouchHelper(new Gestures());
    private int dragFrom = -1;
    private int dragTo;

    UpcomingAdapter(RecyclerView view) {
        this.view = view;
        view.setLayoutManager(new LinearLayoutManager(view.getContext()));
        view.setAdapter(this);
        gestures.attachToRecyclerView(view);
    }

    void reload() {
        if (dragFrom >= 0) return;
        snapshot = MusicPlayerRemote.upcoming();
        rows.clear();
        rows.add(R.string.manual_queue);
        rows.addAll(snapshot);
        rows.add(1 + Math.min(snapshot.size(), MusicPlayerRemote.pendingCount()), R.string.remaining_queue);
        if (snapshot.isEmpty()) rows.add(R.string.queue_none);
        else rows.add(R.string.queue_help);
        notifyDataSetChanged();
    }

    private int songIndex(int row) {
        return row - (row > rows.indexOf(R.string.remaining_queue) ? 2 : 1);
    }

    @Override public int getItemCount() { return rows.size(); }
    @Override public int getItemViewType(int i) { return rows.get(i) instanceof IndexedSong ? 1 : 0; }

    private int dp(int size) {
        return Math.round(view.getResources().getDisplayMetrics().density * size);
    }

    static class Holder extends RecyclerView.ViewHolder {
        TextView title, artist;
        ImageView art, handle;
        Holder(View v) { super(v); }
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        var context = parent.getContext();
        LinearLayout row = new LinearLayout(context);
        row.setLayoutParams(new RecyclerView.LayoutParams(-1, -2));
        row.setPadding(dp(16), dp(8), dp(10), dp(8));
        row.setGravity(Gravity.CENTER_VERTICAL);
        Holder h = new Holder(row);
        h.title = new TextView(context);
        h.title.setTextColor(type == 0 ? 0xff1ed760 : Color.WHITE);
        h.title.setTextSize(type == 0 ? 17 : 15);
        h.title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        if (type == 0) {
            row.addView(h.title);
            return h;
        }
        h.art = new ImageView(context);
        h.art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        row.addView(h.art, dp(44), dp(44));
        LinearLayout info = new LinearLayout(context);
        info.setPadding(dp(12), 0, 0, 0);
        info.setOrientation(LinearLayout.VERTICAL);
        row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        h.artist = new TextView(context);
        h.artist.setTextColor(0xffbbbbbb);
        for (TextView label : new TextView[]{h.title, h.artist}) {
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            info.addView(label);
        }
        h.handle = new ImageView(context);
        h.handle.setImageResource(R.drawable.ic_queue_handle);
        h.handle.setContentDescription(context.getString(R.string.reorder_track));
        row.addView(h.handle, dp(48), dp(48));
        h.handle.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) gestures.startDrag(h);
            return true;
        });
        row.setOnClickListener(v -> {
            int index = h.getBindingAdapterPosition();
            if (index >= 0) MusicPlayerRemote.playSongAt(
                    MusicPlayerRemote.getPosition() + 1 + songIndex(index), true);
        });
        return h;
    }

    @Override public void onBindViewHolder(@NonNull Holder h, int index) {
        if (rows.get(index) instanceof IndexedSong song) {
            h.title.setText(song.getTitle());
            h.artist.setText(TextUtils.join(", ", song.getArtistNames()));
            GlideApp.with(h.art).load(VinylGlideExtension.getSongModel(song)).songOptions(song).into(h.art);
        } else {
            boolean note = index == rows.size() - 1;
            h.title.setTextColor(note ? 0xffaaaaaa : 0xff1ed760);
            h.title.setTextSize(note ? 13 : 17);
            h.title.setText((Integer) rows.get(index));
        }
    }

    private class Gestures extends ItemTouchHelper.SimpleCallback {
        Gestures() { super(ItemTouchHelper.UP | ItemTouchHelper.DOWN, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT); }

        @Override public int getMovementFlags(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder h) {
            return h.getItemViewType() == 0 ? 0 : super.getMovementFlags(rv, h);
        }

        @Override public boolean canDropOver(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder from,
                                             @NonNull RecyclerView.ViewHolder target) {
            return target.getBindingAdapterPosition() > 0 && target.getBindingAdapterPosition() < rows.size() - 1;
        }

        @Override public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder from,
                                         @NonNull RecyclerView.ViewHolder target) {
            int a = from.getBindingAdapterPosition(), b = target.getBindingAdapterPosition();
            if (a < 1 || b < 1) return false;
            if (dragFrom < 0) dragFrom = songIndex(a);
            rows.add(b, rows.remove(a));
            dragTo = songIndex(b);
            notifyItemMoved(a, b);
            return true;
        }

        @Override public void clearView(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder holder) {
            super.clearView(rv, holder);
            if (dragFrom < 0) return;
            int start = dragFrom;
            dragFrom = -1;
            MusicPlayerRemote.editUpcoming(snapshot, start, dragTo, rows.indexOf(R.string.remaining_queue) - 1);
            rv.post(UpcomingAdapter.this::reload);
        }

        @Override public void onSwiped(@NonNull RecyclerView.ViewHolder h, int direction) {
            int index = h.getBindingAdapterPosition();
            if (index > 0) MusicPlayerRemote.editUpcoming(snapshot, songIndex(index), -1, 0);
            view.post(UpcomingAdapter.this::reload);
        }
    }
}
