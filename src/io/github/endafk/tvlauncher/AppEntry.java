package io.github.endafk.tvlauncher;

import android.content.ComponentName;
import android.content.Intent;

/** One launchable app in the wheel and the Featured App picker. */
public final class AppEntry {
    public final String packageName;
    public final String label;
    public final Intent launchIntent;
    public final ComponentName component;

    public AppEntry(String packageName, String label, Intent launchIntent, ComponentName component) {
        this.packageName = packageName;
        this.label = label;
        this.launchIntent = launchIntent;
        this.component = component;
    }
}
