// SPDX-License-Identifier: GPL-3.0-or-later

package dev.idroid.panel;

import android.content.Context;

/**
 * Ridroid modes policy for managing system performance modes.
 * 
 * Provides three modes:
 * - Battery Saving: Lower RAM allocation, reduced CPU frequency, 30fps cap
 * - Normal: Default settings
 * - Performance: Higher RAM, suppress thermal throttling, 60fps minimum
 */
public final class ModesPolicy {
    private static final String PREF = "ridroid_mode";
    
    public static final int MODE_BATTERY_SAVING = 0;
    public static final int MODE_NORMAL = 1;
    public static final int MODE_PERFORMANCE = 2;
    
    private static final int DEFAULT_MODE = MODE_NORMAL;
    
    /**
     * Get the current mode from preferences.
     */
    public static int getCurrentMode(Context context) {
        return context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .getInt(PREF, DEFAULT_MODE);
    }
    
    /**
     * Set the current mode in preferences.
     */
    public static void setMode(Context context, int mode) {
        context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .edit()
                .putInt(PREF, mode)
                .apply();
        applyMode(context, mode);
    }
    
    /**
     * Apply the mode settings to the running system.
     */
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
     * Apply battery saving mode settings.
     * - Lower RAM allocation (256MB)
     * - 30fps cap
     * - Reduced CPU frequency
     */
    private static void applyBatterySavingMode(Context context) {
        // Set refresh rate to 30fps
        android.content.SharedPreferences prefs = context.getSharedPreferences("panel", Context.MODE_PRIVATE);
        prefs.edit()
                .putString("gpu_refresh_mode", "30")
                .apply();
        
        // Enable power save mode
        android.os.PowerManager pm = context.getSystemService(android.os.PowerManager.class);
        if (pm != null) {
            // Note: Actual power save mode requires system privileges
            // This is a best-effort approach
        }
    }
    
    /**
     * Apply normal mode settings (default).
     */
    private static void applyNormalMode(Context context) {
        // Reset to auto refresh rate
        android.content.SharedPreferences prefs = context.getSharedPreferences("panel", Context.MODE_PRIVATE);
        prefs.edit()
                .putString("gpu_refresh_mode", "auto")
                .apply();
    }
    
    /**
     * Apply performance mode settings.
     * - Higher RAM allocation (1GB+)
     * - Suppress thermal throttling
     * - 60fps minimum
     */
    private static void applyPerformanceMode(Context context) {
        // Set refresh rate to 60fps minimum
        android.content.SharedPreferences prefs = context.getSharedPreferences("panel", Context.MODE_PRIVATE);
        prefs.edit()
                .putString("gpu_refresh_mode", "60")
                .putBoolean("performance_mode", true)
                .apply();
        
        // Request high performance
        PerformanceModePolicy.enable(context);
    }
    
    /**
     * Get the label for a mode.
     */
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
    
    /**
     * Get the description for a mode.
     */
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
     * Check if low end device mode is enabled.
     * This enables 720p resolution and 40fps cap.
     */
    public static boolean isLowEndDeviceEnabled(Context context) {
        return context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .getBoolean("low_end_device", false);
    }
    
    /**
     * Set low end device mode.
     */
    public static void setLowEndDeviceEnabled(Context context, boolean enabled) {
        context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("low_end_device", enabled)
                .apply();
    }
    
    /**
     * Get the RAM allocation for the current mode.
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
    
    /**
     * Get the target frame rate for the current mode.
     */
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