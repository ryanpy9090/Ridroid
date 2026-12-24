// SPDX-License-Identifier: GPL-3.0-or-later

package dev.idroid.panel;

import android.content.SharedPreferences;

/** The key bar temporarily switches the selected direct mode to a relative trackpad. */
enum MacTouchMode {
    TOUCHSCREEN(R.string.settings_mac_touchscreen),
    TRACKPAD(R.string.settings_mac_trackpad),
    MOUSE(R.string.settings_mac_mouse);

    private static final String PAD = "mac_trackpad";
    private static final String DIRECT_MOUSE = "mac_touch_mouse";
    /** The trackpad's cursor speed multiplier, as chosen in Settings (1 = as shipped). */
    static final String SPEED = "mac_trackpad_speed";
    private static final float[] SPEEDS = {1f, 1.5f, 2f, 3f};
    private static final String[] SPEED_LABELS = {"1×", "1.5×", "2×", "3×"};
    final int label;

    MacTouchMode(int label) {
        this.label = label;
    }

    static boolean changed(String key) {
        return key == null || PAD.equals(key) || DIRECT_MOUSE.equals(key);
    }

    static MacTouchMode direct(SharedPreferences prefs) {
        return prefs.getBoolean(DIRECT_MOUSE, false) ? MOUSE : TOUCHSCREEN;
    }

    static MacTouchMode get(SharedPreferences prefs) {
        return prefs.getBoolean(PAD, false) ? TRACKPAD : direct(prefs);
    }

    static void choose(Ui ui, SharedPreferences prefs) {
        MacTouchMode[] modes = values();
        String[] labels = new String[modes.length];
        for (int i = 0; i < modes.length; ++i) labels[i] = ui.a.getString(modes[i].label);
        ui.choose(ui.a.getString(R.string.settings_mac_touch), labels, get(prefs).ordinal(),
                which -> modes[which].select(prefs));
    }

    void select(SharedPreferences prefs) {
        SharedPreferences.Editor edit = prefs.edit().putBoolean(PAD, this == TRACKPAD);
        if (this != TRACKPAD) edit.putBoolean(DIRECT_MOUSE, this == MOUSE);
        edit.apply();
    }

    /** The chosen trackpad speed, or 1 when unset or not one of the choices. */
    static float speed(SharedPreferences prefs) {
        return SPEEDS[index(prefs)];
    }

    static String speedLabel(SharedPreferences prefs) {
        return SPEED_LABELS[index(prefs)];
    }

    static void chooseSpeed(Ui ui, SharedPreferences prefs) {
        ui.choose(ui.a.getString(R.string.settings_mac_trackpad_speed), SPEED_LABELS, index(prefs),
                which -> prefs.edit().putFloat(SPEED, SPEEDS[which]).apply());
    }

    private static int index(SharedPreferences prefs) {
        float v = prefs.getFloat(SPEED, 1f);
        for (int i = 0; i < SPEEDS.length; ++i) if (SPEEDS[i] == v) return i;
        return 0;
    }
}
