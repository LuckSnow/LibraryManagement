package com.example.librarymanagement.debug;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.util.AppExecutors;

import org.json.JSONException;

import java.io.IOException;
import java.io.InputStream;

/** Receives the explicit ADB-only development command to seed the installed Debug APK. */
public final class DemoCatalogSeedReceiver extends BroadcastReceiver {
    public static final String ACTION_SEED_DEMO_CATALOG =
            "com.example.librarymanagement.action.SEED_DEMO_CATALOG";
    private static final String TAG = "DemoCatalogSeeder";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!ACTION_SEED_DEMO_CATALOG.equals(intent.getAction())) {
            return;
        }

        PendingResult pendingResult = goAsync();
        Context applicationContext = context.getApplicationContext();
        AppExecutors.getInstance().diskIo().execute(() -> {
            DatabaseHelper databaseHelper = new DatabaseHelper(applicationContext);
            try (InputStream input = applicationContext.getAssets()
                    .open(DemoCatalogSeeder.ASSET_NAME)) {
                DemoCatalogSeeder.SeedResult result = new DemoCatalogSeeder(databaseHelper)
                        .seed(input);
                Log.i(TAG, "Seed completed: inserted=" + result.inserted
                        + ", existing=" + result.existing
                        + ", configuredReadable=" + result.configuredReadable);
            } catch (IOException | JSONException | RuntimeException exception) {
                Log.e(TAG, "Seed failed; database transaction was rolled back.", exception);
            } finally {
                databaseHelper.close();
                pendingResult.finish();
            }
        });
    }
}
