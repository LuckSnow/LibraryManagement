package com.example.librarymanagement.data.local;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.librarymanagement.debug.DemoCatalogSeeder;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.InputStream;

/**
 * Development-only regression test for the Debug demo seeder.
 *
 * <p>It is skipped unless the {@value #SEED_ARGUMENT} instrumentation argument is true.
 */
@RunWith(AndroidJUnit4.class)
public final class DemoCatalogSeederTest {
    private static final String TAG = "DemoCatalogSeeder";
    private static final String SEED_ARGUMENT = "seedDemoCatalog";
    private DatabaseHelper helper;

    @Before
    public void setUp() {
        Context targetContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        helper = new DatabaseHelper(targetContext);
    }

    @After
    public void tearDown() {
        if (helper != null) helper.close();
    }

    @Test
    public void seedsTargetDebugDatabaseOnlyWhenExplicitlyEnabled() throws Exception {
        boolean enabled = Boolean.parseBoolean(InstrumentationRegistry.getArguments()
                .getString(SEED_ARGUMENT, "false"));
        Assume.assumeTrue("Pass seedDemoCatalog=true to run this development seeder.", enabled);

        Context targetContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        DemoCatalogSeeder.SeedResult result;
        try (InputStream input = targetContext.getAssets().open(DemoCatalogSeeder.ASSET_NAME)) {
            result = new DemoCatalogSeeder(helper).seed(input);
        }
        assertTrue("The demo catalog must contain records.", result.total() > 0);
        Log.i(TAG, "Seed completed: inserted=" + result.inserted + ", existing="
                + result.existing + ", configuredReadable=" + result.configuredReadable);
    }

}
