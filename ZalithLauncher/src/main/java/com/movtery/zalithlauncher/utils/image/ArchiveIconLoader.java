package com.movtery.zalithlauncher.utils.image;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.widget.ImageView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class ArchiveIconLoader {
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final ConcurrentHashMap<String, Bitmap> CACHE = new ConcurrentHashMap<>();

    private ArchiveIconLoader() {}

    public static void load(Context context, ImageView imageView, java.io.File archive) {
        final String key = archive.getAbsolutePath() + ":" + archive.lastModified() + ":" + archive.length();
        imageView.setTag(key);
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            imageView.setImageDrawable(new BitmapDrawable(context.getResources(), cached));
            return;
        }
        EXECUTOR.execute(() -> {
            Bitmap bitmap = readIcon(archive);
            if (bitmap == null) return;
            CACHE.put(key, bitmap);
            imageView.post(() -> {
                if (key.equals(imageView.getTag())) {
                    imageView.setImageDrawable(new BitmapDrawable(context.getResources(), bitmap));
                }
            });
        });
    }

    public static void clear(ImageView imageView) {
        imageView.setTag(null);
    }

    private static Bitmap readIcon(java.io.File archive) {
        try (ZipFile zip = new ZipFile(archive)) {
            String iconPath = findIconPath(zip);
            if (iconPath == null) return null;
            ZipEntry entry = zip.getEntry(iconPath);
            if (entry == null || entry.getSize() > 4L * 1024L * 1024L) return null;
            try (InputStream input = zip.getInputStream(entry)) {
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                BitmapFactory.decodeStream(input, null, bounds);
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
                int sample = 1;
                while (bounds.outWidth / sample > 192 || bounds.outHeight / sample > 192) sample *= 2;
                try (InputStream decode = zip.getInputStream(entry)) {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize = sample;
                    options.inPreferredConfig = Bitmap.Config.ARGB_8888;
                    return BitmapFactory.decodeStream(decode, null, options);
                }
            }
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String findIconPath(ZipFile zip) {
        if (zip.getEntry("pack.png") != null) return "pack.png";
        String fabric = readText(zip, "fabric.mod.json");
        if (fabric != null) {
            try {
                Object icon = new JSONObject(fabric).opt("icon");
                if (icon instanceof String && zip.getEntry((String) icon) != null) return (String) icon;
                if (icon instanceof JSONObject) {
                    JSONObject icons = (JSONObject) icon;
                    java.util.Iterator<String> keys = icons.keys();
                    String selected = null;
                    int largest = -1;
                    while (keys.hasNext()) {
                        String size = keys.next();
                        int dimension = Integer.parseInt(size);
                        if (dimension > largest && icons.optString(size).length() > 0) {
                            largest = dimension;
                            selected = icons.optString(size);
                        }
                    }
                    if (selected != null && zip.getEntry(selected) != null) return selected;
                }
            } catch (Exception ignored) {}
        }
        String quilt = readText(zip, "quilt.mod.json");
        if (quilt != null) {
            try {
                JSONObject metadata = new JSONObject(quilt).optJSONObject("quilt_loader");
                if (metadata != null) metadata = metadata.optJSONObject("metadata");
                if (metadata != null) {
                    String icon = metadata.optString("icon", "");
                    if (!icon.isEmpty() && zip.getEntry(icon) != null) return icon;
                }
            } catch (Exception ignored) {}
        }
        String[] common = {"icon.png", "logo.png", "assets/icon.png"};
        for (String path : common) if (zip.getEntry(path) != null) return path;
        return null;
    }

    private static String readText(ZipFile zip, String path) {
        ZipEntry entry = zip.getEntry(path);
        if (entry == null || entry.getSize() > 512L * 1024L) return null;
        try (InputStream input = zip.getInputStream(entry);
             java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            return output.toString("UTF-8");
        } catch (Exception ignored) {
            return null;
        }
    }
}
