package com.hexas1x.notes;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.text.Html;
import android.text.Spanned;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ImageUtils {
    private static final int MAX_IMPORT_DIMENSION = 1600;
    private static final Pattern IMG_SRC = Pattern.compile(
            "src\\s*=\\s*['\"]([^'\"]+)['\"]", Pattern.CASE_INSENSITIVE);

    private ImageUtils() {
    }

    public static String importImage(Context context, Uri uri) {
        InputStream in = null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            in = context.getContentResolver().openInputStream(uri);
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, bounds);
            in.close();
            in = null;
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            int sample = 1;
            while (Math.max(bounds.outWidth / sample, bounds.outHeight / sample)
                    > MAX_IMPORT_DIMENSION * 2) {
                sample *= 2;
            }

            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            in = context.getContentResolver().openInputStream(uri);
            if (in == null) return null;
            Bitmap bitmap = BitmapFactory.decodeStream(in, null, options);
            in.close();
            in = null;
            if (bitmap == null) return null;

            bitmap = rotateByExif(context, uri, bitmap);
            bitmap = scaleDown(bitmap, MAX_IMPORT_DIMENSION);

            File dir = imagesDir(context);
            if (!dir.exists() && !dir.mkdirs()) return null;

            File out = new File(dir, "img_" + System.currentTimeMillis() + "_"
                    + (Math.abs(new Random().nextInt(9000)) + 1000) + ".jpg");

            Bitmap flattened = bitmap;
            if (bitmap.hasAlpha()) {
                flattened = Bitmap.createBitmap(
                        bitmap.getWidth(), bitmap.getHeight(), Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(flattened);
                canvas.drawColor(Color.WHITE);
                canvas.drawBitmap(bitmap, 0, 0, null);
            }

            FileOutputStream fos = new FileOutputStream(out);
            try {
                if (!flattened.compress(Bitmap.CompressFormat.JPEG, 88, fos)) {
                    out.delete();
                    return null;
                }
            } finally {
                fos.close();
            }

            if (flattened != bitmap) flattened.recycle();
            bitmap.recycle();
            return out.getAbsolutePath();
        } catch (Exception e) {
            return null;
        } finally {
            closeQuietly(in);
        }
    }

    public static Drawable loadDrawable(Context context, String source, int maxWidth) {
        String path = normalizePath(source);
        if (path == null) return placeholder(context, maxWidth);

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return placeholder(context, maxWidth);
        }

        int sample = 1;
        while (bounds.outWidth / sample > maxWidth * 2
                || bounds.outHeight / sample > 2400) {
            sample *= 2;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        Bitmap bitmap = BitmapFactory.decodeFile(path, options);
        if (bitmap == null) return placeholder(context, maxWidth);

        if (bitmap.getWidth() > maxWidth) {
            int height = Math.max(1,
                    Math.round((float) bitmap.getHeight() * maxWidth / bitmap.getWidth()));
            Bitmap scaled = Bitmap.createScaledBitmap(bitmap, maxWidth, height, true);
            if (scaled != bitmap) bitmap.recycle();
            bitmap = scaled;
        }

        BitmapDrawable drawable = new BitmapDrawable(context.getResources(), bitmap);
        drawable.setBounds(0, 0, bitmap.getWidth(), bitmap.getHeight());
        return drawable;
    }

    @SuppressWarnings("deprecation")
    public static String plainText(String html) {
        if (html == null || html.isEmpty()) return "";
        Spanned spanned = Html.fromHtml(html);
        String text = spanned.toString().replace("\uFFFC", " ");
        return text.replaceAll("\\s+", " ").trim();
    }

    public static boolean isEmptyHtml(String html) {
        if (html == null || html.trim().isEmpty()) return true;
        if (html.toLowerCase(Locale.ROOT).contains("<img")) return false;
        return plainText(html).isEmpty();
    }

    public static void deleteImages(Context context, String html) {
        for (String source : extractImagePaths(html)) {
            String path = normalizePath(source);
            if (path == null) continue;
            File file = new File(path);
            if (isInImagesDir(context, file) && file.exists()) {
                file.delete();
            }
        }
    }

    /** Копирует картинки заметки, чтобы у дубликата были свои файлы. */
    public static String duplicateImages(Context context, String html) {
        if (html == null || html.isEmpty()) return "";
        Matcher matcher = IMG_SRC.matcher(html);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String source = matcher.group(1);
            String path = normalizePath(source);
            String replacement = source;
            if (path != null) {
                File original = new File(path);
                if (isInImagesDir(context, original) && original.exists()) {
                    String name = original.getName();
                    int dot = name.lastIndexOf('.');
                    String extension = dot >= 0 ? name.substring(dot) : ".jpg";
                    File copy = new File(imagesDir(context),
                            "img_" + System.currentTimeMillis() + "_"
                                    + (Math.abs(new Random().nextInt(9000)) + 1000)
                                    + extension);
                    try {
                        copyFile(original, copy);
                        replacement = copy.getAbsolutePath();
                    } catch (IOException ignored) {
                    }
                }
            }
            String quote = matcher.group().contains("'") ? "'" : "\"";
            matcher.appendReplacement(result, Matcher.quoteReplacement(
                    "src=" + quote + replacement + quote));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private static void copyFile(File source, File destination) throws IOException {
        FileInputStream in = new FileInputStream(source);
        FileOutputStream out = new FileOutputStream(destination);
        try {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
            }
            try {
                out.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static Set<String> extractImagePaths(String html) {
        Set<String> paths = new HashSet<>();
        if (html == null) return paths;
        Matcher matcher = IMG_SRC.matcher(html);
        while (matcher.find()) {
            String path = matcher.group(1);
            if (path != null && !path.isEmpty()) paths.add(path);
        }
        return paths;
    }

    private static Bitmap rotateByExif(Context context, Uri uri, Bitmap bitmap) {
        InputStream in = null;
        try {
            in = context.getContentResolver().openInputStream(uri);
            if (in == null) return bitmap;
            ExifInterface exif = new ExifInterface(in);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);

            Matrix matrix = new Matrix();
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    matrix.postRotate(90);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    matrix.postRotate(180);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    matrix.postRotate(270);
                    break;
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                    matrix.postScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                    matrix.postScale(1, -1);
                    break;
                case ExifInterface.ORIENTATION_TRANSPOSE:
                    matrix.postRotate(90);
                    matrix.postScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_TRANSVERSE:
                    matrix.postRotate(270);
                    matrix.postScale(-1, 1);
                    break;
                default:
                    return bitmap;
            }

            Bitmap rotated = Bitmap.createBitmap(
                    bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            if (rotated != bitmap) bitmap.recycle();
            return rotated;
        } catch (Exception e) {
            return bitmap;
        } finally {
            closeQuietly(in);
        }
    }

    private static Bitmap scaleDown(Bitmap source, int max) {
        int width = source.getWidth();
        int height = source.getHeight();
        if (width <= max && height <= max) return source;

        float ratio = Math.min((float) max / width, (float) max / height);
        int newWidth = Math.max(1, Math.round(width * ratio));
        int newHeight = Math.max(1, Math.round(height * ratio));
        Bitmap scaled = Bitmap.createScaledBitmap(source, newWidth, newHeight, true);
        if (scaled != source) source.recycle();
        return scaled;
    }

    private static Drawable placeholder(Context context, int maxWidth) {
        int width = Math.max(1, maxWidth);
        int height = Math.max(1, Math.round(width * 0.55f));
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        int background = ThemeManager.color(context, R.attr.notesSurfaceVariant);
        int foreground = ThemeManager.color(context, R.attr.notesOnSurfaceVariant);
        canvas.drawColor(background);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.argb(0x66, Color.red(foreground), Color.green(foreground),
                Color.blue(foreground)));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2f, width / 120f));
        RectF frame = new RectF(width * 0.2f, height * 0.2f, width * 0.8f, height * 0.8f);
        canvas.drawRoundRect(frame, width * 0.04f, width * 0.04f, paint);

        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(width * 0.36f, height * 0.36f, width * 0.045f, paint);

        Path mountain = new Path();
        mountain.moveTo(width * 0.24f, height * 0.7f);
        mountain.lineTo(width * 0.42f, height * 0.46f);
        mountain.lineTo(width * 0.54f, height * 0.6f);
        mountain.lineTo(width * 0.63f, height * 0.5f);
        mountain.lineTo(width * 0.76f, height * 0.7f);
        mountain.close();
        canvas.drawPath(mountain, paint);

        BitmapDrawable drawable = new BitmapDrawable(context.getResources(), bitmap);
        drawable.setBounds(0, 0, width, height);
        return drawable;
    }

    private static File imagesDir(Context context) {
        return new File(context.getFilesDir(), "images");
    }

    private static boolean isInImagesDir(Context context, File file) {
        try {
            String dir = imagesDir(context).getCanonicalPath();
            String path = file.getCanonicalPath();
            return path.startsWith(dir + File.separator);
        } catch (IOException e) {
            return false;
        }
    }

    private static String normalizePath(String source) {
        if (source == null) return null;
        String value = source.trim();
        if (value.isEmpty()) return null;
        if (value.startsWith("file://")) {
            try {
                return Uri.parse(value).getPath();
            } catch (Exception e) {
                return null;
            }
        }
        return value;
    }

    private static void closeQuietly(InputStream in) {
        if (in != null) {
            try {
                in.close();
            } catch (IOException ignored) {
            }
        }
    }
}
