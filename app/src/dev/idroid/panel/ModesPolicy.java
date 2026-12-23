// SPDX-License-Identifier: GPL-3.0-or-later

package dev.idroid.panel;

import android.content.Context;

/**
 * Ridroid modes policy for managing system performance modes.
 *
 * Provides three modes:
 * - Battery Saving: lower RAM allocation, reduced CPU frequency, 30fps cap
 * - Normal: default settings
 * - Performance: higher RAM, suppress thermal throttling, 60fps minimum
 *
 * The frame-rate dimension rides the tree's own refresh limit (Gpu.RefreshMode,
 * which becomes ikernel's --refresh on both the GPU-drawn and the CPU-drawn
 * boot): Battery Saving caps at 30 Hz, Normal and Performance leave the
 * screen's own rate. The RAM figures state what each mode asks of the guest;
 * this tree's ikernel sizes the guest's memory itself and takes no memory
 * argument, so Kernel.java consumes none of them yet.
 */
public final class ModesPolicy {
    private static final String PREF = "ridroid_mode";

    public static final int MODE_BATTERY_SAVING = 0;
    public static final int MODE_NORMAL = 1;
    public static final int MODE_PERFORMANCE = 2;

    private static final int DEFAULT_MODE = MODE_NORMAL;

    private ModesPolicy() { }

    /** Get the current mode from preferences. */
    public static int getCurrentMode(Context context) {
        return context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .getInt(PREF, DEFAULT_MODE);
    }

    /** Set the current mode in preferences and apply it at once. */
    public static void setMode(Context context, int mode) {
        context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .edit()
                .putInt(PREF, mode)
                .apply();
        applyMode(context, mode);
    }

    /** Apply the mode settings to the running system. */
    public static void applyMode(Context context, int mode) {
        switch (mode) {
            case MODE_BATTERY_SAVING:
                applyBatterySavingMode(context);
                break;
            case MODE_PERFORMANCE:
                applyPerformanceMode(context);
                break;
            case MODE_NORMAL:
            default:
                applyNormalMode(context);
                break;
        }
    }

    /**
     * Battery Saving: cap the panel at 30 fps (the refresh limit Settings'
     * Display page shows, so the choice stays visible there) and take the CPU
     * and GPU off the performance lock.
     */
    private static void applyBatterySavingMode(Context context) {
        Gpu.RefreshMode.HZ30.save(context);
        PerformanceModePolicy.disable(context);
    }

    /** Normal: the screen's own rate, no performance lock. */
    private static void applyNormalMode(Context context) {
        Gpu.RefreshMode.AUTO.save(context);
        PerformanceModePolicy.disable(context);
    }

    /**
     * Performance: the screen's own rate, never capped below it (a floor cannot
     * be asked of ikernel's --refresh, and 60 would slow a 120 Hz screen), plus
     * the CPU and GPU frequency locks and thermal suppression where the device
     * allows them.
     */
    private static void applyPerformanceMode(Context context) {
        Gpu.RefreshMode.AUTO.save(context);
        PerformanceModePolicy.enable(context);
    }

    /** Get the label for a mode. */
    public static String getModeLabel(Context context, int mode) {
        switch (mode) {
            case MODE_BATTERY_SAVING:
                return context.getString(R.string.mode_battery_saving);
            case MODE_PERFORMANCE:
                return context.getString(R.string.mode_performance);
            case MODE_NORMAL:
            default:
                return context.getString(R.string.mode_normal);
        }
    }

    /** Get the description for a mode. */
    public static String getModeDescription(Context context, int mode) {
        switch (mode) {
            case MODE_BATTERY_SAVING:
                return context.getString(R.string.mode_battery_saving_desc);
            case MODE_PERFORMANCE:
                return context.getString(R.string.mode_performance_desc);
            case MODE_NORMAL:
            default:
                return context.getString(R.string.mode_normal_desc);
        }
    }

    /**
     * Whether low end device mode is enabled: 720p resolution and a 40fps cap.
     * Kept from the old fork; this tree has no consumer for it yet.
     */
    public static boolean isLowEndDeviceEnabled(Context context) {
        return context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .getBoolean("low_end_device", false);
    }

    /** Set low end device mode. */
    public static void setLowEndDeviceEnabled(Context context, boolean enabled) {
        context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("low_end_device", enabled)
                .apply();
    }

    /**
     * The RAM allocation the mode asks of the guest. This tree's ikernel sizes
     * the guest's memory itself and takes no memory argument, so nothing
     * consumes this yet; kept so the modes' numbers stay stated in one place.
     */
    public static long getRamAllocation(Context context) {
        int mode = getCurrentMode(context);
        switch (mode) {
            case MODE_BATTERY_SAVING:
                return 256L * 1024 * 1024; // 256MB
            case MODE_PERFORMANCE:
                return 1024L * 1024 * 1024; // 1GB
            case MODE_NORMAL:
            default:
                return 512L * 1024 * 1024; // 512MB
        }
    }

    /** The target frame rate for the current mode. */
    public static int getTargetFrameRate(Context context) {
        int mode = getCurrentMode(context);
        switch (mode) {
            case MODE_BATTERY_SAVING:
                return 30;
            case MODE_PERFORMANCE:
                return 60;
            case MODE_NORMAL:
            default:
                return 60;
        }
    }
}
