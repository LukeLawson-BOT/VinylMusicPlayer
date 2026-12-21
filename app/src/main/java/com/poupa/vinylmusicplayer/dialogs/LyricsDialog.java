package com.poupa.vinylmusicplayer.dialogs;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import com.poupa.vinylmusicplayer.R;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;

import com.afollestad.materialdialogs.MaterialDialog;
import com.poupa.vinylmusicplayer.model.lyrics.Lyrics;

/**
 * @author Karim Abou Zeid (kabouzeid)
 */
public class LyricsDialog extends DialogFragment {
    public static LyricsDialog create(@NonNull Lyrics lyrics) {
        LyricsDialog dialog = new LyricsDialog();
        Bundle args = new Bundle();
        args.putString("title", lyrics.song.getTitle());
        args.putString("lyrics", lyrics.getText());
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        String title = requireArguments().getString("title");
        String text = requireArguments().getString("lyrics");
        MaterialDialog dialog = new MaterialDialog.Builder(requireContext())
                .title(title)
                .content(text)
                .positiveText(R.string.copy_all_lyrics)
                .onPositive((d, which) -> {
                    ClipboardManager clipboard = (ClipboardManager)
                            requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(ClipData.newPlainText(title, text));
                })
                .negativeText(android.R.string.cancel)
                .build();
        dialog.getContentView().setTextIsSelectable(true);
        return dialog;
    }
}
