package com.example.campusfix.util;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Shrinks a photo before it is uploaded: smaller size, upright, saved as JPEG. */
public final class ImageCompressor {

    public static final int MAX_SIDE = 1280;
    public static final int JPEG_QUALITY = 80;

    private ImageCompressor() {
    }

    /**
     * Reads the image at {@code source} and writes a smaller copy into {@code outputFolder}.
     * Call this off the main thread.
     *
     * @return the new JPEG file
     * @throws IOException if the image cannot be read or written
     */
    public static File compress(Context context, Uri source, File outputFolder)
            throws IOException {
        ContentResolver resolver = context.getContentResolver();

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = resolver.openInputStream(source)) {
            if (in == null) {
                throw new IOException("Cannot open " + source);
            }
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("Not an image: " + source);
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, MAX_SIDE);
        Bitmap decoded;
        try (InputStream in = resolver.openInputStream(source)) {
            if (in == null) {
                throw new IOException("Cannot open " + source);
            }
            decoded = BitmapFactory.decodeStream(in, null, options);
        }
        if (decoded == null) {
            throw new IOException("Could not decode " + source);
        }

        Bitmap result = decoded;
        int rotation = readRotation(resolver, source);
        float scale = Math.min(1f,
                (float) MAX_SIDE / Math.max(decoded.getWidth(), decoded.getHeight()));
        if (rotation != 0 || scale < 1f) {
            Matrix matrix = new Matrix();
            matrix.postScale(scale, scale);
            matrix.postRotate(rotation);
            result = Bitmap.createBitmap(decoded, 0, 0,
                    decoded.getWidth(), decoded.getHeight(), matrix, true);
            if (result != decoded) {
                decoded.recycle();
            }
        }

        if (!outputFolder.exists() && !outputFolder.mkdirs()) {
            throw new IOException("Cannot create " + outputFolder);
        }
        File output = File.createTempFile("report_small_", ".jpg", outputFolder);
        try (FileOutputStream out = new FileOutputStream(output)) {
            result.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
        } finally {
            result.recycle();
        }
        return output;
    }

    /** The largest power of two that still keeps the longest side at or above maxSide. */
    public static int sampleSizeFor(int width, int height, int maxSide) {
        int longest = Math.max(width, height);
        int sample = 1;
        while (longest / (sample * 2) >= maxSide) {
            sample *= 2;
        }
        return sample;
    }

    /** Degrees the picture must be turned to stand upright, from its EXIF tag. */
    private static int readRotation(ContentResolver resolver, Uri source) {
        try (InputStream in = resolver.openInputStream(source)) {
            if (in == null) {
                return 0;
            }
            ExifInterface exif = new ExifInterface(in);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }
        } catch (IOException e) {
            return 0;
        }
    }
}