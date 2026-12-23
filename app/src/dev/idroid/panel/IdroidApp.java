// SPDX-License-Identifier: GPL-3.0-or-later

package dev.idroid.panel;

import android.app.Application;
import android.content.Context;
import android.content.res.Resources;

/**
 * Gives the application context the language chosen in Settings (AppLanguage) and starts the
 * optional privilege backend listener without blocking startup.
 */
public final class IdroidApp extends Application {
    private volatile String localizedTag = "";
    private volatile Context localized;

    @Override
    public void onCreate() {
        super.onCreate();
        // The privilege backend is optional: an init that fails (a repackaged install whose
        // data or provider is not as expected, #4491) must not abort the whole app's start.
        try {
            HostPrivilege.init(this);
        } catch (Throwable t) {
            android.util.Log.w("iDroid", "privilege backend unavailable", t);
        }
        // The saved Ridroid mode holds without opening Settings: Performance's
        // frequency locks and thermal thread start with the app, and the mode's
        // refresh limit rides the next boot (Kernel's --refresh).
        try {
            ModesPolicy.applyMode(this, ModesPolicy.getCurrentMode(this));
        } catch (Throwable t) {
            android.util.Log.w("iDroid", "modes apply failed", t);
        }
    }

    @Override
    public Resources getResources() {
        // The system calls this before onCreate (theme inflation): any failure here is a
        // crash loop with no way in, so fall back to the unwrapped resources instead (#4491).
        try {
            String tag = AppLanguage.saved(this);
            if (tag.isEmpty()) return super.getResources();
            Context c = localized;
            if (c == null || !tag.equals(localizedTag)) {
                synchronized (this) {
                    if (localized == null || !tag.equals(localizedTag)) {
                        localized = AppLanguage.wrap(getBaseContext(), tag);
                        localizedTag = tag;
                    }
                    c = localized;
                }
            }
            return c.getResources();
        } catch (Throwable t) {
            android.util.Log.w("iDroid", "app language resources unavailable", t);
            localized = null;
            return super.getResources();
        }
    }
}
