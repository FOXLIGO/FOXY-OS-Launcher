package com.foxy.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {
    private static final String THERMAL_CONTROL_PKG = "com.a33.thermalcontrol";
    private static final String PREFS_NAME = "foxy_launcher_prefs";
    private static final String KEY_DEFAULT_WP_SET = "foxy_default_wp_set";

    private CategoryStore categoryStore;
    private AppAdapter adapter;
    private final List<AppEntry> allApps = new ArrayList<AppEntry>();
    private String currentCategory = CategoryStore.CAT_ALL;
    private boolean drawerOpen = false;

    // Blurred wallpaper cache (invalidated on ACTION_WALLPAPER_CHANGED)
    private Bitmap blurredWallpaper = null;
    private boolean blurDirty = true;

    // Home screen views
    private View wallpaperTouchArea;
    private ImageButton btnAppDrawer;

    // Drawer overlay views
    private View drawerOverlay;
    private ImageView ivDrawerBlur;
    private View drawerContent;
    private Button btnCloseDrawer;
    private Button tabGames;
    private Button tabBooks;
    private Button tabPc;
    private Button tabAll;
    private GridView gridApps;
    private TextView tvEmpty;

    private boolean pkgReceiverRegistered = false;
    private boolean wallReceiverRegistered = false;

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            reloadInstalledApps();
            applyFilter();
        }
    };

    private final BroadcastReceiver wallpaperReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            blurDirty = true;
            if (drawerOpen) {
                refreshDrawerBlur();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setupEdgeToEdgeBars();
        setContentView(R.layout.activity_main);

        categoryStore = new CategoryStore(this);
        adapter = new AppAdapter(this);

        bindViews();
        applySystemBarInsets();
        updateGridColumns(getResources().getConfiguration());
        wireListeners();

        reloadInstalledApps();
        selectCategory(CategoryStore.CAT_ALL);
        setDrawerOpen(false);
        registerReceivers();
        applyDefaultWallpaperOnce();
    }

    private void applyDefaultWallpaperOnce() {
        SharedPreferences sp = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (sp.getBoolean(KEY_DEFAULT_WP_SET, false)) {
            return;
        }
        List<File> files = WallpaperPickerActivity.listWallpaperFiles();
        if (files.isEmpty()) {
            return;
        }
        InputStream in = null;
        try {
            in = new FileInputStream(files.get(0));
            WallpaperManager.getInstance(this).setStream(in);
            sp.edit().putBoolean(KEY_DEFAULT_WP_SET, true).apply();
            blurDirty = true;
        } catch (Throwable ignored) {
            // Do not crash on first run if wallpaper service is still initializing
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {}
            }
        }
    }

    private void setupEdgeToEdgeBars() {
        Window window = getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        );
    }

    private void applySystemBarInsets() {
        final int baseSidePad = dpToPx(14);
        final int baseTopPad = dpToPx(12);
        final int baseBotPad = dpToPx(10);
        final int baseFabMargin = dpToPx(20);

        // Apply fallback dimens immediately before first layout pass
        int statusH = getSystemDimenPx("status_bar_height");
        int navH = getSystemDimenPx("navigation_bar_height");
        updateInsets(statusH, navH, 0, 0, baseSidePad, baseTopPad, baseBotPad, baseFabMargin);

        View root = findViewById(R.id.root_container);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                updateInsets(
                        insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetBottom(),
                        insets.getSystemWindowInsetLeft(),
                        insets.getSystemWindowInsetRight(),
                        baseSidePad,
                        baseTopPad,
                        baseBotPad,
                        baseFabMargin
                );
                return insets;
            }
        });
    }

    private void updateInsets(int top, int bottom, int left, int right,
                              int baseSide, int baseTop, int baseBot, int baseFabMargin) {
        drawerContent.setPadding(
                baseSide + left,
                baseTop + top,
                baseSide + right,
                baseBot + bottom
        );
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) btnAppDrawer.getLayoutParams();
        lp.bottomMargin = baseFabMargin + bottom;
        btnAppDrawer.setLayoutParams(lp);
    }

    private int getSystemDimenPx(String name) {
        int resId = getResources().getIdentifier(name, "dimen", "android");
        return resId > 0 ? getResources().getDimensionPixelSize(resId) : 0;
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // Pressing Home returns cleanly to the wallpaper Home Screen
        if (drawerOpen) {
            setDrawerOpen(false);
        }
    }

    @Override
    protected void onDestroy() {
        if (pkgReceiverRegistered) {
            try {
                unregisterReceiver(packageReceiver);
            } catch (IllegalArgumentException ignored) {}
            pkgReceiverRegistered = false;
        }
        if (wallReceiverRegistered) {
            try {
                unregisterReceiver(wallpaperReceiver);
            } catch (IllegalArgumentException ignored) {}
            wallReceiverRegistered = false;
        }
        if (blurredWallpaper != null && !blurredWallpaper.isRecycled()) {
            blurredWallpaper.recycle();
            blurredWallpaper = null;
        }
        super.onDestroy();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateGridColumns(newConfig);
    }

    @Override
    public void onBackPressed() {
        if (drawerOpen) {
            setDrawerOpen(false);
        }
    }

    private void bindViews() {
        wallpaperTouchArea = findViewById(R.id.wallpaper_touch_area);
        btnAppDrawer = (ImageButton) findViewById(R.id.btn_app_drawer);

        drawerOverlay = findViewById(R.id.drawer_overlay);
        ivDrawerBlur = (ImageView) findViewById(R.id.iv_drawer_blur);
        drawerContent = findViewById(R.id.drawer_content);
        btnCloseDrawer = (Button) findViewById(R.id.btn_close_drawer);
        tabGames = (Button) findViewById(R.id.tab_games);
        tabBooks = (Button) findViewById(R.id.tab_books);
        tabPc = (Button) findViewById(R.id.tab_pc);
        tabAll = (Button) findViewById(R.id.tab_all);

        gridApps = (GridView) findViewById(R.id.grid_apps);
        tvEmpty = (TextView) findViewById(R.id.tv_empty);

        gridApps.setAdapter(adapter);
    }

    private void updateGridColumns(Configuration cfg) {
        boolean landscape = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE;
        gridApps.setNumColumns(landscape ? 5 : 3);
    }

    private void wireListeners() {
        wallpaperTouchArea.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showWallpaperMenu();
                return true;
            }
        });

        btnAppDrawer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setDrawerOpen(true);
            }
        });

        btnCloseDrawer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setDrawerOpen(false);
            }
        });

        tabGames.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectCategory(CategoryStore.CAT_GAMES);
            }
        });

        tabBooks.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectCategory(CategoryStore.CAT_BOOKS);
            }
        });

        tabPc.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectCategory(CategoryStore.CAT_PC);
            }
        });

        tabAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectCategory(CategoryStore.CAT_ALL);
            }
        });

        gridApps.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                AppEntry entry = adapter.getItem(position);
                launchEntry(entry);
            }
        });

        gridApps.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                AppEntry entry = adapter.getItem(position);
                showAppMenu(entry);
                return true;
            }
        });
    }

    private void setDrawerOpen(boolean open) {
        drawerOpen = open;
        if (open) {
            refreshDrawerBlur();
            btnAppDrawer.setVisibility(View.GONE);
            drawerOverlay.setVisibility(View.VISIBLE);
        } else {
            drawerOverlay.setVisibility(View.GONE);
            btnAppDrawer.setVisibility(View.VISIBLE);
        }
    }

    private void refreshDrawerBlur() {
        if (blurDirty || blurredWallpaper == null || blurredWallpaper.isRecycled()) {
            Bitmap fresh = WallpaperBlurHelper.createBlurredWallpaper(this);
            if (blurredWallpaper != null && !blurredWallpaper.isRecycled()) {
                blurredWallpaper.recycle();
            }
            blurredWallpaper = fresh;
            blurDirty = false;
        }
        if (blurredWallpaper != null) {
            ivDrawerBlur.setBackgroundColor(0x00000000);
            ivDrawerBlur.setImageBitmap(blurredWallpaper);
        } else {
            ivDrawerBlur.setImageDrawable(null);
            ivDrawerBlur.setBackgroundColor(0xD90F172A);
        }
    }

    private void showWallpaperMenu() {
        final String[] items = {"Change Wallpaper", "System Settings"};
        new AlertDialog.Builder(this)
                .setTitle("FOXY OS Home")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            try {
                                Intent pick = new Intent(MainActivity.this, WallpaperPickerActivity.class);
                                startActivity(pick);
                            } catch (Exception e) {
                                Toast.makeText(MainActivity.this, "Cannot open Wallpaper Picker", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            openSystemSettings();
                        }
                    }
                })
                .show();
    }

    private void openSystemSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        } catch (Exception e) {
            Toast.makeText(MainActivity.this, "Cannot open Settings", Toast.LENGTH_SHORT).show();
        }
    }

    private void registerReceivers() {
        IntentFilter pkgFilter = new IntentFilter();
        pkgFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        pkgFilter.addDataScheme("package");
        registerReceiver(packageReceiver, pkgFilter);
        pkgReceiverRegistered = true;

        IntentFilter wallFilter = new IntentFilter(Intent.ACTION_WALLPAPER_CHANGED);
        registerReceiver(wallpaperReceiver, wallFilter);
        wallReceiverRegistered = true;
    }

    private void reloadInstalledApps() {
        allApps.clear();
        PackageManager pm = getPackageManager();
        String selfPkg = getPackageName();

        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> resolved = pm.queryIntentActivities(mainIntent, 0);
        if (resolved != null) {
            for (ResolveInfo ri : resolved) {
                String pkg = ri.activityInfo.packageName;
                if (selfPkg.equals(pkg)) {
                    continue;
                }
                CharSequence labelSeq = ri.loadLabel(pm);
                String label = labelSeq == null ? pkg : labelSeq.toString().trim();
                Drawable icon = ri.loadIcon(pm);
                allApps.add(new AppEntry(pkg, ri.activityInfo.name, label, icon, false));
            }
        }

        Collections.sort(allApps, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
    }

    private void selectCategory(String category) {
        currentCategory = category;
        updateTabStyles();
        applyFilter();
    }

    private void updateTabStyles() {
        styleTab(tabGames, CategoryStore.CAT_GAMES.equals(currentCategory));
        styleTab(tabBooks, CategoryStore.CAT_BOOKS.equals(currentCategory));
        styleTab(tabPc, CategoryStore.CAT_PC.equals(currentCategory));
        styleTab(tabAll, CategoryStore.CAT_ALL.equals(currentCategory));
    }

    private void styleTab(Button btn, boolean active) {
        btn.setBackgroundResource(active ? R.drawable.bg_tab_active : R.drawable.bg_tab_idle);
        btn.setTextColor(active ? 0xFFF97316 : 0xFFCBD5E1);
    }

    private void applyFilter() {
        List<AppEntry> filtered = new ArrayList<AppEntry>();
        boolean hasThermal = false;

        for (AppEntry entry : allApps) {
            if (THERMAL_CONTROL_PKG.equals(entry.packageName)) {
                hasThermal = true;
            }
            if (categoryStore.matchesCategory(entry, currentCategory)) {
                filtered.add(entry);
            }
        }

        if (CategoryStore.CAT_PC.equals(currentCategory) && !hasThermal) {
            filtered.add(0, new AppEntry(
                    THERMAL_CONTROL_PKG,
                    "",
                    "Thermal Control",
                    getResources().getDrawable(R.mipmap.ic_launcher),
                    true
            ));
        }

        adapter.setItems(filtered);
        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void launchEntry(AppEntry entry) {
        if (THERMAL_CONTROL_PKG.equals(entry.packageName) && entry.isBuiltinShortcut) {
            launchThermalControl();
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            intent.setComponent(new ComponentName(entry.packageName, entry.activityName));
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Unable to launch " + entry.label, Toast.LENGTH_SHORT).show();
        }
    }

    private void launchThermalControl() {
        Intent launch = getPackageManager().getLaunchIntentForPackage(THERMAL_CONTROL_PKG);
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);
        } else {
            Toast.makeText(this, "Thermal Control not installed", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAppMenu(final AppEntry entry) {
        if (entry.isBuiltinShortcut) {
            launchThermalControl();
            return;
        }
        final String currentPin = categoryStore.getUserPin(entry.packageName);
        List<String> options = new ArrayList<String>();
        options.add("Pin to Games");
        options.add("Pin to Books");
        options.add("Pin to PC Display");
        if (currentPin != null) {
            options.add("Reset Category (Auto)");
        }
        options.add("App Info");
        options.add("Uninstall");

        final String[] items = options.toArray(new String[0]);

        new AlertDialog.Builder(this)
                .setTitle(entry.label)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String choice = items[which];
                        if ("Pin to Games".equals(choice)) {
                            categoryStore.setUserPin(entry.packageName, CategoryStore.CAT_GAMES);
                            applyFilter();
                            Toast.makeText(MainActivity.this, entry.label + " pinned to Games", Toast.LENGTH_SHORT).show();
                        } else if ("Pin to Books".equals(choice)) {
                            categoryStore.setUserPin(entry.packageName, CategoryStore.CAT_BOOKS);
                            applyFilter();
                            Toast.makeText(MainActivity.this, entry.label + " pinned to Books", Toast.LENGTH_SHORT).show();
                        } else if ("Pin to PC Display".equals(choice)) {
                            categoryStore.setUserPin(entry.packageName, CategoryStore.CAT_PC);
                            applyFilter();
                            Toast.makeText(MainActivity.this, entry.label + " pinned to PC Display", Toast.LENGTH_SHORT).show();
                        } else if ("Reset Category (Auto)".equals(choice)) {
                            categoryStore.setUserPin(entry.packageName, null);
                            applyFilter();
                            Toast.makeText(MainActivity.this, entry.label + " reset to auto", Toast.LENGTH_SHORT).show();
                        } else if ("App Info".equals(choice)) {
                            Intent info = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                            info.setData(Uri.parse("package:" + entry.packageName));
                            startActivity(info);
                        } else if ("Uninstall".equals(choice)) {
                            Intent un = new Intent(Intent.ACTION_DELETE);
                            un.setData(Uri.parse("package:" + entry.packageName));
                            startActivity(un);
                        }
                    }
                })
                .show();
    }
}
