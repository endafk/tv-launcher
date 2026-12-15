package io.github.endafk.tvlauncher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Discovers the user-facing launchable apps, excludes the Zen/Zeasn/vendor
 * internals defined in the spec, de-duplicates by package and sorts A–Z.
 */
public final class AppRepository {
    private static final Set<String> EXCLUDED = new HashSet<>(Arrays.asList(
            "com.oneterra.litelauncher",
            "com.techgenius.tvoslauncher",
            "com.zeasn.launcher",
            "zeasn.open.technical.tv.store",
            "com.zeasn.asdprovider.zhiyuan_hisi3751v350",
            "com.hisilicon.tv.service",
            "com.hisilicon.tv.menu",
            "com.hisilicon.tvsetting",
            "com.hisilicon.tvui",
            "com.mstar.netflixobserver",
            "com.cvte.startpartnertv",
            "com.cvte.startpartnertvvod"
    ));

    public static List<AppEntry> load(Context context) {
        PackageManager pm = context.getPackageManager();
        String self = context.getPackageName();
        Map<String, AppEntry> byPackage = new HashMap<>();

        for (String category : new String[]{
                Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent query = new Intent(Intent.ACTION_MAIN).addCategory(category);
            List<ResolveInfo> resolved = pm.queryIntentActivities(query, 0);
            for (ResolveInfo ri : resolved) {
                ActivityInfo ai = ri.activityInfo;
                if (ai == null) {
                    continue;
                }
                String pkg = ai.packageName;
                ApplicationInfo appInfo = ai.applicationInfo;
                if (pkg == null || pkg.isEmpty() || pkg.equals(self)
                        || EXCLUDED.contains(pkg) || byPackage.containsKey(pkg)
                        || appInfo == null || !appInfo.enabled || !ai.enabled) {
                    continue;
                }
                ComponentName component = new ComponentName(pkg, ai.name);
                Intent launch = new Intent(Intent.ACTION_MAIN)
                        .addCategory(category)
                        .setComponent(component);
                String label;
                try {
                    label = ri.loadLabel(pm).toString();
                } catch (Throwable t) {
                    label = pkg;
                }
                if (label == null || label.trim().isEmpty()) {
                    label = pkg;
                }
                byPackage.put(pkg, new AppEntry(pkg, label, launch, component));
            }
        }

        List<AppEntry> apps = new ArrayList<>(byPackage.values());
        final Collator collator = Collator.getInstance(Locale.getDefault());
        collator.setStrength(Collator.PRIMARY);
        apps.sort((a, b) -> {
            int c = collator.compare(a.label, b.label);
            return c != 0 ? c : a.packageName.compareTo(b.packageName);
        });
        return apps;
    }

    private AppRepository() {
    }
}
