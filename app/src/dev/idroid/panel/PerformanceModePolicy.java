// SPDX-License-Identifier: GPL-3.0-or-later

package dev.idroid.panel;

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
 */
public final class PerformanceModePolicy {
    private static final String TAG = "iDroid";
    private static final String PREF = "performance_mode";
    
    private static volatile boolean enabled = false;
    private static Thread thermalThread;
    private static volatile boolean running = false;
    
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