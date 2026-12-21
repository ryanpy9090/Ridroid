// SPDX-License-Identifier: GPL-3.0-or-later

package com.ridroid.app;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

/**
 * Ridroid performance mode policy for enhanced system performance.
 * 
 * Features:
 * - Higher RAM allocation for guest OS
 * - Suppress thermal throttling
 * - Priority scheduling for guest processes
 * - Lock CPU frequency to high performance
 * - Frame rate control (30/60/120 FPS, Auto)
 */
public final class PerformanceModePolicy {
    private static final String TAG = "iDroid";
    private static final String PREF = "performance_mode";
    private static final String FPS_PREF = "fps_mode";
    
    // FPS Mode constants
    public static final int FPS_AUTO = 0;      // Match device refresh rate
    public static final int FPS_120 = 120;     // High performance 120 FPS
    public static final int FPS_60 = 60;       // Power saving 60 FPS
    public static final int FPS_30 = 30;       // Low-end device 30 FPS
    
    private static volatile boolean enabled = false;
    private static Thread thermalThread;
    private static volatile boolean running = false;
    
    /**
     * Get the current FPS mode from preferences.
     */
    public static int getFpsMode(Context context) {
        return context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .getInt(FPS_PREF, FPS_AUTO);
    }
    
    /**
     * Set the FPS mode.
     */
    public static void setFpsMode(Context context, int fpsMode) {
        context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .edit()
                .putInt(FPS_PREF, fpsMode)
                .apply();
        
        // Apply the frame rate
        applyFpsMode(context, fpsMode);
    }
    
    /**
     * Get the effective frame rate based on device capabilities.
     * Returns the actual FPS to use, considering device max refresh rate.
     */
    public static int getEffectiveFps(Context context) {
        int mode = getFpsMode(context);
        if (mode == FPS_AUTO) {
            // Get device max refresh rate
            float maxRefresh = getDeviceMaxRefreshRate(context);
            if (maxRefresh >= 120f) return FPS_120;
            if (maxRefresh >= 60f) return FPS_60;
            return FPS_30;
        }
        return mode;
    }
    
    /**
     * Get the device's maximum refresh rate.
     */
    public static float getDeviceMaxRefreshRate(Context context) {
        try {
            android.hardware.display.DisplayManager dm = 
                    context.getSystemService(android.hardware.display.DisplayManager.class);
            if (dm == null) return 60f;
            android.view.Display display = dm.getDisplay(android.view.Display.DEFAULT_DISPLAY);
            if (display == null) return 60f;
            
            float maxRate = 60f;
            for (android.view.Display.Mode mode : display.getSupportedModes()) {
                maxRate = Math.max(maxRate, mode.getRefreshRate());
            }
            return maxRate;
        } catch (Exception e) {
            return 60f;
        }
    }
    
    /**
     * Check if device supports 120Hz.
     */
    public static boolean supports120Hz(Context context) {
        return getDeviceMaxRefreshRate(context) >= 120f;
    }
    
    /**
     * Apply the FPS mode to the system.
     */
    private static void applyFpsMode(Context context, int fpsMode) {
        // Update GPU refresh mode
        String modeStr;
        switch (fpsMode) {
            case FPS_120:
                modeStr = "120";
                break;
            case FPS_60:
                modeStr = "60";
                break;
            case FPS_30:
                modeStr = "30";
                break;
            default:
                modeStr = "auto";
                break;
        }
        context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .edit()
                .putString("gpu_refresh_mode", modeStr)
                .apply();
    }
    
    /**
     * Get FPS mode label for UI.
     */
    public static String getFpsModeLabel(Context context, int mode) {
        switch (mode) {
            case FPS_120:
                return "120 FPS (High Performance)";
            case FPS_60:
                return "60 FPS (Power Saving)";
            case FPS_30:
                return "30 FPS";
            case FPS_AUTO:
            default:
                float maxHz = getDeviceMaxRefreshRate(context);
                return "Auto (up to " + Math.round(maxHz) + " Hz)";
        }
    }
    
    /**
     * Get FPS mode description for UI.
     */
    public static String getFpsModeDescription(Context context, int mode) {
        switch (mode) {
            case FPS_120:
                return "Ultra smooth animations for 120Hz displays. Best for gaming. Uses more battery.";
            case FPS_60:
                return "Standard smooth experience. Saves battery. Good for daily use.";
            case FPS_30:
                return "Lowest power consumption. For low-end devices.";
            case FPS_AUTO:
            default:
                return "Automatically match device refresh rate for optimal balance.";
        }
    }
    
    // Display Mode constants
    public static final int DISPLAY_MODE_NORMAL = 0;       // 1080p @ 60 FPS
    public static final int DISPLAY_MODE_BATTERY_SAVING = 1; // 720p @ 60 FPS
    public static final int DISPLAY_MODE_PERFORMANCE = 2;   // 4K @ 120 FPS
    
    /**
     * Get display mode label for UI.
     */
    public static String getDisplayModeLabel(Context context, int mode) {
        switch (mode) {
            case DISPLAY_MODE_PERFORMANCE:
                return "Performance (4K @ 120 FPS)";
            case DISPLAY_MODE_BATTERY_SAVING:
                return "Battery Saving (720p @ 60 FPS)";
            case DISPLAY_MODE_NORMAL:
            default:
                return "Normal (1080p @ 60 FPS)";
        }
    }
    
    /**
     * Get display mode description for UI.
     */
    public static String getDisplayModeDescription(Context context, int mode) {
        switch (mode) {
            case DISPLAY_MODE_PERFORMANCE:
                return "4K resolution @ 120 FPS. Ultra smooth and sharp. For gaming and high-end devices. Uses more battery and GPU.";
            case DISPLAY_MODE_BATTERY_SAVING:
                return "720p resolution @ 60 FPS. Maximum battery saving. Lower GPU usage.";
            case DISPLAY_MODE_NORMAL:
            default:
                return "1080p resolution @ 60 FPS. Balanced performance and battery.";
        }
    }
    
    /**
     * Get resolution for display mode.
     */
    public static int[] getResolutionForMode(Context context, int mode) {
        switch (mode) {
            case DISPLAY_MODE_PERFORMANCE:
                // 4K: 3840x2160 or device max
                int[] maxRes = getDeviceMaxResolution(context);
                return new int[] {Math.min(maxRes[0], 3840), Math.min(maxRes[1], 2160)};
            case DISPLAY_MODE_BATTERY_SAVING:
                // 720p
                return new int[] {1280, 720};
            case DISPLAY_MODE_NORMAL:
            default:
                // 1080p
                return new int[] {1920, 1080};
        }
    }
    
    /**
     * Get FPS for display mode.
     */
    public static int getFpsForMode(Context context, int mode) {
        switch (mode) {
            case DISPLAY_MODE_PERFORMANCE:
                return supports120Hz(context) ? FPS_120 : FPS_60;
            case DISPLAY_MODE_BATTERY_SAVING:
            case DISPLAY_MODE_NORMAL:
            default:
                return FPS_60;
        }
    }
    
    /**
     * Get device's maximum resolution.
     */
    public static int[] getDeviceMaxResolution(Context context) {
        try {
            android.util.DisplayMetrics metrics = new android.util.DisplayMetrics();
            android.view.Display display = context.getDisplay();
            if (display == null) return new int[] {1920, 1080};
            display.getRealMetrics(metrics);
            return new int[] {metrics.widthPixels, metrics.heightPixels};
        } catch (Exception e) {
            return new int[] {1920, 1080};
        }
    }
    
    /**
     * Set display mode (resolution + FPS).
     */
    public static void setDisplayMode(Context context, int mode) {
        int[] resolution = getResolutionForMode(context, mode);
        int fps = getFpsForMode(context, mode);
        
        // Save display mode
        context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .edit()
                .putInt("display_mode", mode)
                .putInt("display_width", resolution[0])
                .putInt("display_height", resolution[1])
                .putInt("display_fps", fps)
                .apply();
        
        // Apply FPS
        setFpsMode(context, fps);
        
        Log.i(TAG, "Display mode set: " + resolution[0] + "x" + resolution[1] + " @ " + fps + " FPS");
    }
    
    /**
     * Get current display mode.
     */
    public static int getCurrentDisplayMode(Context context) {
        return context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .getInt("display_mode", DISPLAY_MODE_NORMAL);
    }
    
    // MediaTek/SoC detection for device-specific optimizations
    public static final String SOC_MTK_MT6789 = "MT6789";   // Helio G99
    public static final String SOC_MTK_MT6893 = "MT6893";   // Helio G99
    public static final String SOC_MTK_MT6895 = "MT6895";   // Dimensity 9000
    public static final String SOC_MTK_MT6983 = "MT6983";   // Dimensity 9000
    public static final String SOC_MTK_MT6985 = "MT6985";   // Dimensity 9200
    
    /**
     * Get the device's SoC model.
     */
    public static String getSocModel() {
        if (Build.VERSION.SDK_INT >= 31) {
            return Build.SOC_MODEL;
        }
        return null;
    }
    
    /**
     * Check if device is MediaTek Helio G99/G100.
     */
    public static boolean isHelioG99() {
        String soc = getSocModel();
        return soc != null && (soc.contains("MT6789") || soc.contains("MT6893"));
    }
    
    /**
     * Check if device is MediaTek Dimensity 9000 series.
     */
    public static boolean isDimensity9000() {
        String soc = getSocModel();
        return soc != null && (soc.contains("MT6895") || soc.contains("MT6983") || soc.contains("MT6985"));
    }
    
    /**
     * Check if device is TECNO brand.
     */
    public static boolean isTecnoDevice() {
        return Build.MANUFACTURER != null && Build.MANUFACTURER.equalsIgnoreCase("TECNO");
    }
    
    /**
     * Check if device is Samsung Exynos.
     */
    public static boolean isSamsungExynos() {
        if (Build.MANUFACTURER != null && Build.MANUFACTURER.equalsIgnoreCase("Samsung")) {
            String soc = getSocModel();
            return soc != null && soc.contains("Exynos");
        }
        return false;
    }
    
    /**
     * Check if device has Mali-G78 (Galaxy S21 FE Exynos).
     */
    public static boolean isGalaxyS21FE() {
        if (isSamsungExynos()) {
            String device = Build.DEVICE;
            return device != null && device.contains("r8q");
        }
        return false;
    }
    
    /**
     * Get optimized settings for the device.
     */
    public static int[] getOptimizedSettings(Context context) {
        if (isDimensity9000()) {
            // Dimensity 9000: Performance mode, 4K @ 120 FPS
            return new int[] {DISPLAY_MODE_PERFORMANCE, FPS_120};
        }
        if (isHelioG99()) {
            // Helio G99: Normal mode, 1080p @ 60 FPS (safe defaults)
            return new int[] {DISPLAY_MODE_NORMAL, FPS_60};
        }
        if (isTecnoDevice()) {
            // TECNO devices: Conservative settings for stability
            return new int[] {DISPLAY_MODE_NORMAL, FPS_60};
        }
        if (isGalaxyS21FE()) {
            // Galaxy S21 FE Exynos: Normal mode, 1080p @ 60 FPS
            // Mali-G78 may need special handling
            return new int[] {DISPLAY_MODE_NORMAL, FPS_60};
        }
        // Default: Auto based on device capabilities
        return new int[] {DISPLAY_MODE_NORMAL, FPS_AUTO};
    }
    
    /**
     * Apply device-specific optimizations.
     */
    public static void applyDeviceOptimizations(Context context) {
        int[] settings = getOptimizedSettings(context);
        setDisplayMode(context, settings[0]);
        setFpsMode(context, settings[1]);
        
        Log.i(TAG, "Applied optimizations for " + getSocModel() + ": mode=" + settings[0] + ", fps=" + settings[1]);
    }
    
    /**
     * Enable performance mode.
     */
    public static void enable(Context context) {
        if (enabled) return;
        enabled = true;
        
        Log.i(TAG, "Enabling Ridroid performance mode");
        
        // Save preference
        context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PREF, true)
                .apply();
        
        // Apply performance settings
        applyHighPerformanceSettings();
        startThermalSuppression();
    }
    
    /**
     * Disable performance mode.
     */
    public static void disable(Context context) {
        if (!enabled) return;
        enabled = false;
        
        Log.i(TAG, "Disabling Ridroid performance mode");
        
        // Save preference
        context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PREF, false)
                .apply();
        
        // Stop thermal suppression
        stopThermalSuppression();
        
        // Restore normal settings
        restoreNormalSettings();
    }
    
    /**
     * Check if performance mode is enabled.
     */
    public static boolean isEnabled(Context context) {
        return context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .getBoolean(PREF, false);
    }
    
    /**
     * Toggle performance mode.
     */
    public static void toggle(Context context, boolean enable) {
        if (enable) {
            enable(context);
        } else {
            disable(context);
        }
    }
    
    /**
     * Apply high performance CPU settings.
     * This attempts to lock CPU frequency to maximum on supported devices.
     */
    private static void applyHighPerformanceSettings() {
        // Try to set CPU governor to performance
        writeToFile("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor", "performance");
        writeToFile("/sys/devices/system/cpu/cpu0/cpufreq/scaling_min_freq", getMaxCpuFreq());
        
        // Try to enable all CPU cores
        for (int i = 0; i < 8; i++) {
            writeToFile("/sys/devices/system/cpu/cpu" + i + "/online", "1");
        }
        
        // Try to set GPU to high performance
        writeToFile("/sys/class/kgsl/kgsl-3d0/devfreq/governor", "performance");
        writeToFile("/sys/class/kgsl/kgsl-3d0/force_clk_on", "1");
        writeToFile("/sys/class/kgsl/kgsl-3d0/force_bus_on", "1");
        writeToFile("/sys/class/kgsl/kgsl-3d0/force_rail_on", "1");
        
        // Try to set GPU frequency
        writeToFile("/sys/class/kgsl/kgsl-3d0/devfreq/max_freq", getMaxGpuFreq());
        writeToFile("/sys/class/kgsl/kgsl-3d0/devfreq/min_freq", getMaxGpuFreq());
    }
    
    /**
     * Restore normal CPU settings.
     */
    private static void restoreNormalSettings() {
        // Reset CPU governor to interactive/schedutil
        writeToFile("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor", "schedutil");
        
        // Reset GPU settings
        writeToFile("/sys/class/kgsl/kgsl-3d0/force_clk_on", "0");
        writeToFile("/sys/class/kgsl/kgsl-3d0/force_bus_on", "0");
        writeToFile("/sys/class/kgsl/kgsl-3d0/force_rail_on", "0");
    }
    
    /**
     * Start thermal throttling suppression thread.
     * This monitors and attempts to reduce thermal throttling events.
     */
    private static void startThermalSuppression() {
        if (thermalThread != null && thermalThread.isAlive()) return;
        
        running = true;
        thermalThread = new Thread(() -> {
            Log.i(TAG, "Starting thermal suppression thread");
            
            while (running && !Thread.currentThread().isInterrupted()) {
                try {
                    // Try to read and adjust thermal zone settings
                    // This is device-specific and may not work on all devices
                    
                    // Attempt to disable thermal throttling (requires root)
                    // Note: This is a best-effort approach and may not work on all devices
                    writeToFile("/sys/devices/virtual/thermal/thermal_zone0/mode", "disabled");
                    writeToFile("/sys/devices/virtual/thermal/thermal_zone1/mode", "disabled");
                    
                    // Try to increase thermal thresholds
                    writeToFile("/sys/class/thermal/thermal_zone0/trip_point_0_temp", "85000");
                    writeToFile("/sys/class/thermal/thermal_zone0/trip_point_1_temp", "95000");
                    
                    // Sleep for 5 seconds before next check
                    Thread.sleep(5000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    // Ignore errors - device may not support these paths
                }
            }
            
            Log.i(TAG, "Thermal suppression thread stopped");
        }, "ridroid-thermal");
        thermalThread.setPriority(Thread.MAX_PRIORITY);
        thermalThread.start();
    }
    
    /**
     * Stop thermal throttling suppression thread.
     */
    private static void stopThermalSuppression() {
        running = false;
        if (thermalThread != null) {
            thermalThread.interrupt();
            try {
                thermalThread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            thermalThread = null;
        }
        
        // Re-enable thermal throttling
        writeToFile("/sys/devices/virtual/thermal/thermal_zone0/mode", "enabled");
        writeToFile("/sys/devices/virtual/thermal/thermal_zone1/mode", "enabled");
    }
    
    /**
     * Write to a sysfs file.
     */
    private static void writeToFile(String path, String value) {
        try {
            File file = new File(path);
            if (file.exists() && file.canWrite()) {
                FileWriter writer = new FileWriter(file);
                writer.write(value);
                writer.close();
            }
        } catch (IOException e) {
            // Silently ignore - device may not support this path
        }
    }
    
    /**
     * Get the maximum CPU frequency.
     */
    private static String getMaxCpuFreq() {
        try {
            File file = new File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq");
            if (file.exists()) {
                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file));
                String freq = reader.readLine();
                reader.close();
                return freq != null ? freq.trim() : "0";
            }
        } catch (IOException e) {
            // Ignore
        }
        return "0";
    }
    
    /**
     * Get the maximum GPU frequency.
     */
    private static String getMaxGpuFreq() {
        try {
            File file = new File("/sys/class/kgsl/kgsl-3d0/devfreq/max_freq");
            if (file.exists()) {
                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file));
                String freq = reader.readLine();
                reader.close();
                return freq != null ? freq.trim() : "0";
            }
        } catch (IOException e) {
            // Ignore
        }
        return "0";
    }
    
    /**
     * Get recommended RAM allocation for performance mode.
     */
    public static long getPerformanceRamAllocation() {
        return 1024L * 1024 * 1024; // 1GB
    }
    
    /**
     * Get recommended RAM allocation for battery saving mode.
     */
    public static long getBatterySavingRamAllocation() {
        return 256L * 1024 * 1024; // 256MB
    }
    
    /**
     * Get recommended RAM allocation for normal mode.
     */
    public static long getNormalRamAllocation() {
        return 512L * 1024 * 1024; // 512MB
    }
}