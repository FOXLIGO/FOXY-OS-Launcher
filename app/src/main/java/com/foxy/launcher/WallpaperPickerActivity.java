package com.foxy.launcher;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class WallpaperPickerActivity extends Activity {
    public static final String WALLPAPER_DIR = "/system/media/wallpapers";
    private static final int REQ_PICK_IMAGE = 1001;
    private static final int THUMB_TARGET_WIDTH = 320;

    private GridView gridWallpapers;
    private TextView tvEmpty;
    private final List<File> wallpaperFiles = new ArrayList<File>();
    private final List<Bitmap> thumbs = new ArrayList<Bitmap>();
    private WallpaperAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wallpaper_picker);

        Button btnPickStorage = (Button) findViewById(R.id.btn_pick_storage);
        Button btnClose = (Button) findViewById(R.id.btn_close_picker);
        gridWallpapers = (GridView) findViewById(R.id.grid_wallpapers);
        tvEmpty = (TextView) findViewById(R.id.tv_wp_empty);

        updateColumns(getResources().getConfiguration());
        loadWallpapers();

        adapter = new WallpaperAdapter();
        gridWallpapers.setAdapter(adapter);
        tvEmpty.setVisibility(wallpaperFiles.isEmpty() ? View.VISIBLE : View.GONE);

        btnPickStorage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                    pick.setType("image/*");
                    pick.addCategory(Intent.CATEGORY_OPENABLE);
                    startActivityForResult(Intent.createChooser(pick, "Pick Wallpaper Image"), REQ_PICK_IMAGE);
                } catch (Exception e) {
                    Toast.makeText(WallpaperPickerActivity.this, "No image picker available", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        gridWallpapers.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                applyWallpaperFile(wallpaperFiles.get(position));
            }
        });
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateColumns(newConfig);
    }

    @Override
    protected void onDestroy() {
        for (Bitmap bmp : thumbs) {
            if (bmp != null && !bmp.isRecycled()) {
                bmp.recycle();
            }
        }
        thumbs.clear();
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            applyWallpaperUri(data.getData());
        }
    }

    private void updateColumns(Configuration cfg) {
        boolean landscape = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE;
        gridWallpapers.setNumColumns(landscape ? 3 : 2);
    }

    public static List<File> listWallpaperFiles() {
        List<File> result = new ArrayList<File>();
        File dir = new File(WALLPAPER_DIR);
        if (!dir.exists() || !dir.isDirectory()) {
            return result;
        }
        File[] files = dir.listFiles();
        if (files == null) {
            return result;
        }
        Arrays.sort(files, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        for (File f : files) {
            if (!f.isFile()) continue;
            String n = f.getName().toLowerCase(Locale.US);
            if (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp")) {
                result.add(f);
            }
        }
        return result;
    }

    private void loadWallpapers() {
        wallpaperFiles.clear();
        thumbs.clear();
        List<File> found = listWallpaperFiles();
        for (File f : found) {
            wallpaperFiles.add(f);
            thumbs.add(decodeSampledBitmap(f.getAbsolutePath(), THUMB_TARGET_WIDTH));
        }
    }

    private static Bitmap decodeSampledBitmap(String path, int reqWidth) {
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, opts);
            int inSampleSize = 1;
            if (opts.outWidth > reqWidth) {
                int halfW = opts.outWidth / 2;
                while ((halfW / inSampleSize) >= reqWidth) {
                    inSampleSize *= 2;
                }
            }
            opts.inJustDecodeBounds = false;
            opts.inSampleSize = inSampleSize;
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            return BitmapFactory.decodeFile(path, opts);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void applyWallpaperFile(File file) {
        InputStream in = null;
        try {
            in = new FileInputStream(file);
            WallpaperManager.getInstance(this).setStream(in);
            Toast.makeText(this, "Wallpaper applied", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } catch (Exception e) {
            Toast.makeText(this, "Failed to apply wallpaper", Toast.LENGTH_SHORT).show();
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {}
            }
        }
    }

    private void applyWallpaperUri(Uri uri) {
        InputStream in = null;
        try {
            in = getContentResolver().openInputStream(uri);
            if (in == null) {
                Toast.makeText(this, "Cannot read selected image", Toast.LENGTH_SHORT).show();
                return;
            }
            WallpaperManager.getInstance(this).setStream(in);
            Toast.makeText(this, "Wallpaper applied", Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } catch (Exception e) {
            Toast.makeText(this, "Failed to apply wallpaper", Toast.LENGTH_SHORT).show();
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {}
            }
        }
    }

    private final class WallpaperAdapter extends BaseAdapter {
        private final LayoutInflater inflater = LayoutInflater.from(WallpaperPickerActivity.this);

        @Override
        public int getCount() {
            return wallpaperFiles.size();
        }

        @Override
        public File getItem(int position) {
            return wallpaperFiles.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder h;
            if (convertView == null) {
                convertView = inflater.inflate(R.layout.item_wallpaper, parent, false);
                h = new ViewHolder();
                h.thumb = (ImageView) convertView.findViewById(R.id.iv_wp_thumb);
                h.name = (TextView) convertView.findViewById(R.id.tv_wp_name);
                convertView.setTag(h);
            } else {
                h = (ViewHolder) convertView.getTag();
            }

            File f = wallpaperFiles.get(position);
            Bitmap bmp = thumbs.get(position);
            if (bmp != null) {
                h.thumb.setImageBitmap(bmp);
            } else {
                h.thumb.setImageDrawable(null);
            }
            String label = f.getName();
            int dot = label.lastIndexOf('.');
            if (dot > 0) {
                label = label.substring(0, dot);
            }
            h.name.setText(label);
            return convertView;
        }
    }

    private static final class ViewHolder {
        ImageView thumb;
        TextView name;
    }
}
