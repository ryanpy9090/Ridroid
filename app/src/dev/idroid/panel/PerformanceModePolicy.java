// SPDX-License-Identifier: GPL-3.0-or-later

package dev.idroid.panel;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileReader;
import java.io.BufferedReader;
import java.io.FileWriter;
import java.io.IOException;

/**
 * Ridroid performance mode policy: what Performance mode turns on.
 *
 * - Locks the CPU and GPU governors high (best-effort sysfs writes: they land
 *   where the device allows them, silently nowhere where it does not).
 * - Holds a thread that keeps telling the thermal zones to hold off, so the
 *   frame rate does not sink under a throttling device.
 *
 * Ported from the old fork's PerformanceModePolicy; the FPS and display-mode
 * selection it also carried is this tree's own Settings (Gpu.RefreshMode and
 * the Display page), so only the behavior the modes apply lives here.
 */
public final class PerformanceModePolicy {
    private static final String TAG = "iDroid";
    private static final String PREF = "performance_mode";

    private static volatile boolean enabled = false;
    private static Thread thermalThread;
    private static volatile boolean running = false;

    private PerformanceModePolicy() { }

    /** Whether performance mode is enabled. */
    public static boolean isEnabled(Context context) {
        return context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .getBoolean(PREF, false);
    }

    /**
     * Enable performance mode: the frequency locks and the thermal-suppression
     * thread. Safe to call again while it runs; called at every app start for
     * the saved mode (IdroidApp), so a dead thread is started again.
     */
    public static void enable(Context context) {
        if (thermalThread != null && thermalThread.isAlive()) return;
        enabled = true;
        Log.i(TAG, "Enabling Ridroid performance mode");
        context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PREF, true)
                .apply();
        applyHighPerformanceSettings();
        startThermalSuppression();
    }

    /**
     * Disable performance mode: stop the thermal thread and give the
     * governors back. A no-op when the mode was never on in this process and
     * left no preference behind; the sysfs state of a past session is undone
     * all the same, it outlives the process.
     */
    public static void disable(Context context) {
        boolean was = isEnabled(context);
        context.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .edit()
                .putBoolean(PREF, false)
                .apply();
        if (!was && !enabled && (thermalThread == null || !thermalThread.isAlive())) return;
        enabled = false;
        Log.i(TAG, "Disabling Ridroid performance mode");
        stopThermalSuppression();
        restoreNormalSettings();
    }

    /** Turn performance mode on or off. */
    public static void toggle(Context context, boolean enable) {
        if (enable) {
            enable(context);
        } else {
            disable(context);
        }
    }

    /**
     * Lock the CPU and GPU to their top governors and frequencies. Best-effort:
     * every write may fail (no root, another SoC's paths), which is fine.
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

    /** Give the governors back to the system. */
    private static void restoreNormalSettings() {
        // Reset CPU governor to interactive/schedutil
        writeToFile("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor", "schedutil");

        // Reset GPU settings
        writeToFile("/sys/class/kgsl/kgsl-3d0/force_clk_on", "0");
        writeToFile("/sys/class/kgsl/kgsl-3d0/force_bus_on", "0");
        writeToFile("/sys/class/kgsl/kgsl-3d0/force_rail_on", "0");
    }

    /**
     * The thermal-suppression thread: every few seconds it tells the thermal
     * zones to stay enabled-but-patient (raises the trip points where the
     * device exposes them), so a hot phone keeps its frame rate. Device
     * specific by nature; every failure is ignored.
     */
    private static void startThermalSuppression() {
        if (thermalThread != null && thermalThread.isAlive()) return;

        running = true;
        thermalThread = new Thread(() -> {
            Log.i(TAG, "Starting thermal suppression thread");

            while (running && !Thread.currentThread().isInterrupted()) {
                try {
                    // Attempt to disable thermal throttling (requires root)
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

    /** Stop the thermal-suppression thread and re-enable throttling. */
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

    /** Write to a sysfs file, silently doing nothing where it cannot. */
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

    /** The device's maximum CPU frequency, or 0 when unknown. */
    private static String getMaxCpuFreq() {
        try {
            File file = new File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq");
            if (file.exists()) {
                BufferedReader reader = new BufferedReader(new FileReader(file));
                String freq = reader.readLine();
                reader.close();
                return freq != null ? freq.trim() : "0";
            }
        } catch (IOException e) {
            // Ignore
        }
        return "0";
    }

    /** The device's maximum GPU frequency, or 0 when unknown. */
    private static String getMaxGpuFreq() {
        try {
            File file = new File("/sys/class/kgsl/kgsl-3d0/devfreq/max_freq");
            if (file.exists()) {
                BufferedReader reader = new BufferedReader(new FileReader(file));
                String freq = reader.readLine();
                reader.close();
                return freq != null ? freq.trim() : "0";
            }
        } catch (IOException e) {
            // Ignore
        }
        return "0";
    }

    /** The RAM allocation performance mode asks of the guest. */
    public static long getPerformanceRamAllocation() {
        return 1024L * 1024 * 1024; // 1GB
    }

    /** The RAM allocation battery saving mode asks of the guest. */
    public static long getBatterySavingRamAllocation() {
        return 256L * 1024 * 1024; // 256MB
    }

    /** The RAM allocation normal mode asks of the guest. */
    public static long getNormalRamAllocation() {
        return 512L * 1024 * 1024; // 512MB
    }
}
