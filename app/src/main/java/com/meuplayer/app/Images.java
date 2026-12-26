package com.meuplayer.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Baixa logos e capas, com memória para não baixar de novo. */
final class Images {
    private static final ExecutorService POOL = Executors.newFixedThreadPool(4);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 8)) {
                @Override
                protected int sizeOf(String key, Bitmap b) {
                    return b.getByteCount();
                }
            };

    /** Quadro com as iniciais por baixo e a imagem por cima. */
    static final class Art extends FrameLayout {
        private final TextView initials;
        private final ImageView image;

        Art(Context c) {
            super(c);
            setBackground(Ui.box(c, 0xFF211737, 14));
            setClipToOutline(true);
            initials = Ui.text(c, "", 24, Ui.LILAC);
            initials.setGravity(Gravity.CENTER);
            addView(initials, new LayoutParams(-1, -1));
            image = new ImageView(c);
            addView(image, new LayoutParams(-1, -1));
        }

        void set(String name, String url, boolean poster) {
            String n = name.trim();
            initials.setText(n.substring(0, Math.min(2, n.length())).toUpperCase());
            initials.setVisibility(VISIBLE);
            int pad = poster ? 0 : Ui.dp(getContext(), 10);
            image.setPadding(pad, pad, pad, pad);
            image.setScaleType(poster ? ImageView.ScaleType.CENTER_CROP : ImageView.ScaleType.FIT_CENTER);
            image.setImageDrawable(null);
            image.setTag(url);
            if (url == null || !url.startsWith("http")) return;
            Bitmap hit = CACHE.get(url);
            if (hit != null) {
                show(hit);
                return;
            }
            POOL.execute(() -> {
                // Se o quadro já foi reaproveitado em outro item, não baixa.
                if (!url.equals(image.getTag())) return;
                Bitmap b = download(url);
                if (b == null) return;
                CACHE.put(url, b);
                MAIN.post(() -> {
                    if (url.equals(image.getTag())) show(b);
                });
            });
        }

        private void show(Bitmap b) {
            image.setImageBitmap(b);
            initials.setVisibility(INVISIBLE);
        }
    }

    private static Bitmap download(String url) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(10000);
            c.setRequestProperty("User-Agent", "VelunTV/1.1");
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    if (out.size() > 4_000_000) return null;
                }
                byte[] data = out.toByteArray();
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(data, 0, data.length, o);
                o.inSampleSize = 1;
                while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 500) o.inSampleSize *= 2;
                o.inJustDecodeBounds = false;
                return BitmapFactory.decodeByteArray(data, 0, data.length, o);
            }
        } catch (Exception e) {
            return null;
        }
    }
}
