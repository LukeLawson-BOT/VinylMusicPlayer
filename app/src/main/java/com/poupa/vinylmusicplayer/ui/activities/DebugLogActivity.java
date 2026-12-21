package com.poupa.vinylmusicplayer.ui.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.ui.activities.base.AbsBaseActivity;
import com.poupa.vinylmusicplayer.util.DebugLog;

import java.util.List;

public class DebugLogActivity extends AbsBaseActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView logText;
    private ScrollView scrollView;
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            refreshLogs();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        final LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        final Toolbar toolbar = new Toolbar(this);
        toolbar.setTitle(R.string.debug_logs);
        root.addView(toolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> finish());

        final LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button clear = new Button(this);
        clear.setText(R.string.action_clear);
        clear.setOnClickListener(v -> { DebugLog.clear(); refreshLogs(); });
        Button share = new Button(this);
        share.setText(R.string.action_share);
        share.setOnClickListener(v -> shareLogs());
        actions.addView(clear, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        actions.addView(share, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        root.addView(actions);

        scrollView = new ScrollView(this);
        logText = new TextView(this);
        logText.setTextIsSelectable(true);
        logText.setTextSize(12);
        logText.setTypeface(android.graphics.Typeface.MONOSPACE);
        int padding = dp(12);
        logText.setPadding(padding, padding, padding, padding);
        scrollView.addView(logText);
        root.addView(scrollView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        refreshLogs();
    }

    @Override protected void onResume() {
        super.onResume();
        handler.post(refresh);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(refresh);
        super.onPause();
    }

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }

    private void refreshLogs() {
        final List<String> entries = DebugLog.snapshot();
        final StringBuilder text = new StringBuilder();
        for (String entry : entries) text.append(entry).append('\n');
        logText.setText(text.length() == 0 ? getString(R.string.debug_logs_empty) : text.toString());
        scrollView.post(() -> scrollView.fullScroll(ScrollView.FOCUS_DOWN));
    }

    private void shareLogs() {
        final StringBuilder text = new StringBuilder();
        for (String entry : DebugLog.snapshot()) text.append(entry).append('\n');
        final Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.debug_logs));
        intent.putExtra(Intent.EXTRA_TEXT, text.length() == 0 ? getString(R.string.debug_logs_empty) : text.toString());
        startActivity(Intent.createChooser(intent, getString(R.string.action_share)));
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
