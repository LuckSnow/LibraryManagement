package com.example.librarymanagement.ui.user;

import android.os.Bundle;
import android.widget.SeekBar;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.databinding.ActivityPreferencesBinding;
import com.example.librarymanagement.domain.AppPreferences;
import com.example.librarymanagement.domain.ReaderPreferences;
import com.example.librarymanagement.ui.UiUtils;
import com.example.librarymanagement.util.AppExecutors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;

public final class PreferencesActivity extends UserProtectedActivity {
    private ActivityPreferencesBinding binding;
    private AppPreferences appPreferences;
    private ReaderPreferences readerPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPreferencesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBars(this, binding.getRoot());
        appPreferences = new AppPreferences(this);
        readerPreferences = new ReaderPreferences(this);
        binding.backButton.setOnClickListener(view -> finish());
        binding.wifiOnlySwitch.setChecked(appPreferences.wifiOnly());
        binding.readerDarkSwitch.setChecked(readerPreferences.darkMode());
        int fontProgress = Math.round(readerPreferences.fontSize() - ReaderPreferences.MIN_FONT_SIZE);
        binding.fontSizeSeek.setProgress(fontProgress);
        updateFontLabel(readerPreferences.fontSize());
        binding.wifiOnlySwitch.setOnCheckedChangeListener((button, checked) ->
                appPreferences.setWifiOnly(checked));
        binding.readerDarkSwitch.setOnCheckedChangeListener((button, checked) ->
                readerPreferences.setDarkMode(checked));
        binding.fontSizeSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                float size = ReaderPreferences.MIN_FONT_SIZE + progress;
                updateFontLabel(size);
                if (fromUser) readerPreferences.setFontSize(size);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        binding.clearCacheButton.setOnClickListener(view -> confirmClearCache());
    }

    @Override protected void onUserAuthorized(User user) { }

    private void confirmClearCache() {
        new MaterialAlertDialogBuilder(this).setTitle(R.string.clear_cache)
                .setMessage(R.string.clear_cache_confirmation)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.clear_cache, (dialog, which) -> {
                    AppExecutors.getInstance().diskIo().execute(() -> {
                        File cache = new File(getCacheDir(), "gutendex_recommendations_v1.json");
                        boolean cleared = !cache.exists() || cache.delete();
                        try {
                            Glide.get(getApplicationContext()).clearDiskCache();
                        } catch (RuntimeException failure) {
                            cleared = false;
                        }
                        boolean result = cleared;
                        AppExecutors.getInstance().mainThread().execute(() -> {
                            Glide.get(getApplicationContext()).clearMemory();
                            if (!isFinishing() && !isDestroyed()) {
                                Toast.makeText(this, result
                                                ? R.string.cache_cleared
                                                : R.string.cache_clear_error,
                                        Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                }).show();
    }

    private void updateFontLabel(float size) {
        binding.fontSizeLabel.setText(getString(R.string.reader_font_size_setting, Math.round(size)));
    }
}
