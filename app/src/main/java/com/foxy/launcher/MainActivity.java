package com.foxy.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String THERMAL_CONTROL_PKG = "com.a33.thermalcontrol";
    private static final long TELEMETRY_INTERVAL_MS = 3000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat clockFormat = new SimpleDateFormat("HH:mm", Locale.US);

    private CategoryStore categoryStore;
    private AppAdapter adapter;
    private final List<AppEntry> allApps = new ArrayList<AppEntry>();
    private String currentCategory = CategoryStore.CAT_ALL;
    private boolean drawerOpen = false;

    // Home screen views
    private View wallpaperTouchArea;
    private TextView tvClock;
    private TextView tvTelemetryPill;
    private ImageButton btnSettings;
    private Button dockGames;
    private Button dockBooks;
    private ImageButton dockDrawer;
    private Button dockPc;
    private Button dockThermal;

    // Drawer overlay views
    private View drawerOverlay;
    private Button btnCloseDrawer;
    private Button tabGames;
    private Button tabBooks;
    private Button tabPc;
    private Button tabAll;
    private GridView gridApps;
    private TextView tvEmpty;

    private boolean receiverRegistered = false;

    private final Runnable periodicTick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            updateTelemetryPill();
            handler.postDelayed(this, TELEMETRY_INTERVAL_MS);
        }
    };

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            reloadInstalledApps();
            applyFilter();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        categoryStore = new CategoryStore(this);
        adapter = new AppAdapter(this);

        bindViews();
        updateGridColumns(getResources().getConfiguration());
        wireListeners();

        reloadInstalledApps();
        selectCategory(CategoryStore.CAT_ALL);
        setDrawerOpen(false);
        updateClock();
        updateTelemetryPill();
        registerPackageReceiver();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // Pressing Home returns cleanly to the live-wallpaper Home Screen
        if (drawerOpen) {
            setDrawerOpen(false);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(periodicTick);
        handler.post(periodicTick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(periodicTick);
    }

    @Override
    protected void onDestroy() {
        if (receiverRegistered) {
            try {
                unregisterReceiver(packageReceiver);
            } catch (IllegalArgumentException ignored) {}
            receiverRegistered = false;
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
        tvClock = (TextView) findViewById(R.id.tv_clock);
        tvTelemetryPill = (TextView) findViewById(R.id.tv_telemetry_pill);
        btnSettings = (ImageButton) findViewById(R.id.btn_settings);

        dockGames = (Button) findViewById(R.id.dock_games);
        dockBooks = (Button) findViewById(R.id.dock_books);
        dockDrawer = (ImageButton) findViewById(R.id.dock_drawer);
        dockPc = (Button) findViewById(R.id.dock_pc);
        dockThermal = (Button) findViewById(R.id.dock_thermal);

        drawerOverlay = findViewById(R.id.drawer_overlay);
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
        // Wallpaper long-press dialog
        wallpaperTouchArea.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showWallpaperMenu();
                return true;
            }
        });

        tvTelemetryPill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchThermalControl();
            }
        });

        btnSettings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSystemSettings();
            }
        });

        // Bottom dock buttons
        dockGames.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openDrawerOn(CategoryStore.CAT_GAMES);
            }
        });

        dockBooks.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openDrawerOn(CategoryStore.CAT_BOOKS);
            }
        });

        dockDrawer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openDrawerOn(CategoryStore.CAT_ALL);
            }
        });

        dockPc.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openDrawerOn(CategoryStore.CAT_PC);
            }
        });

        dockThermal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchThermalControl();
            }
        });

        // Drawer header + tabs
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

    private void openDrawerOn(String category) {
        selectCategory(category);
        setDrawerOpen(true);
    }

    private void setDrawerOpen(boolean open) {
        drawerOpen = open;
        drawerOverlay.setVisibility(open ? View.VISIBLE : View.GONE);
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
                                Intent pick = new Intent(Intent.ACTION_SET_WALLPAPER);
                                startActivity(Intent.createChooser(pick, "Choose Wallpaper"));
                            } catch (Exception e) {
                                Toast.makeText(MainActivity.this, "No wallpaper picker found", Toast.LENGTH_SHORT).show();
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

    private void registerPackageReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        filter.addDataScheme("package");
        registerReceiver(packageReceiver, filter);
        receiverRegistered = true;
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

    private void updateClock() {
        tvClock.setText(clockFormat.format(new Date()));
    }

    private void updateTelemetryPill() {
        tvTelemetryPill.setText(TelemetryReader.readPillText());
    }
}
