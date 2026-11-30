package com.wak3r.app.infrastructure.sms;

import android.content.Context;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.wak3r.app.BuildConfig;
import com.wak3r.app.domain.interfaces.SmsSender;

/**
 * Chooses between real and fake SMS sender.
 * - In release builds, provides the real AndroidSmsSender.
 * - In debug builds, provides a LogSmsSender.
 * - For testing, allows injecting a test-double.
 */
public final class SmsSenderFactory {

    @Nullable
    private static SmsSender testSender;


    public static boolean DEBUG_FORCE_REAL = false;

    private SmsSenderFactory() { }

    /**
     * Provides the appropriate SmsSender instance.
     * If a test sender is injected, it will be returned. Otherwise, it falls back
     * to LogSmsSender for debug builds and AndroidSmsSender for release builds.
     */
    public static SmsSender create(Context context) {
        if (testSender != null) {
            return testSender;
        }
        if (BuildConfig.DEBUG && !DEBUG_FORCE_REAL) {
            return new LogSmsSender();
        }
        return new AndroidSmsSender(context);

    }

    /**
     * Injects a sender for testing purposes.
     * Call with a mock/spy in your test's @Before method.
     * Call with null in your test's @After method to clean up.
     *
     * @param sender The sender to use for tests, or null to reset.
     */
    @VisibleForTesting //test-hook for unit/instrumented tests
    public static void setTestSender(@Nullable SmsSender sender) {
        testSender = sender;
    }
}
