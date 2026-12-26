package com.meuplayer.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;
import java.util.ArrayList;
import java.util.List;

public class PlayerActivity extends Activity {
    // A lista fica na memória para não estourar o limite do Intent.
    private static List<Channel> queue = new ArrayList<>();
    private static int index;

    static void play(Context c, List<Channel> list, int i) {
        queue = new ArrayList<>(list);
        index = i;
        c.startActivity(new Intent(c, PlayerActivity.class));
    }

    private Store store;
    private ExoPlayer player;
    private PlayerView view;
    private TextView info;
    private boolean retried;
    private final Runnable hideInfo = () -> info.setVisibility(View.GONE);

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (queue.isEmpty()) {
            finish();
            return;
        }
        store = new Store(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        view = new PlayerView(this);
        view.setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS);
        root.addView(view);
        info = Ui.text(this, "", 16, Ui.TEXT);
        info.setBackground(Ui.box(this, 0xD9150F22, 18));
        int pad = Ui.dp(this, 16);
        info.setPadding(pad, pad, pad, pad);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        p.setMargins(pad, pad, pad, pad);
        root.addView(info, p);
        setContentView(root);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (store == null) return;
        DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
                .setUserAgent("VelunTV/1.0")
                .setAllowCrossProtocolRedirects(true);
        player = new ExoPlayer.Builder(this)
                .setMediaSourceFactory(new DefaultMediaSourceFactory(new DefaultDataSource.Factory(this, http)))
                .build();
        view.setPlayer(player);
        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(PlaybackException error) {
                if (!retried) {
                    retried = true;
                    start(true);
                } else {
                    show("Não foi possível abrir este conteúdo.\nCódigo: " + error.getErrorCodeName(), false);
                }
            }
        });
        tune();
    }

    private void tune() {
        retried = false;
        Channel c = queue.get(index);
        store.setLast(c);
        start(false);
        show(c.name, true);

        Store.Account a = store.current();
        if (c.type.equals(Channel.LIVE) && a != null && !a.isM3u() && !c.id.isEmpty()) {
            Source.run(() -> Source.guide(a, c.id), new Source.Done<String>() {
                public void ok(String guide) {
                    if (!guide.isEmpty() && queue.get(index) == c) show(c.name + "\n\n" + guide, true);
                }

                public void fail(String message) { }
            });
        }
    }

    /** Na segunda tentativa troca o formato (TS e HLS). */
    private void start(boolean second) {
        Channel c = queue.get(index);
        String url = c.url;
        MediaItem.Builder item = new MediaItem.Builder();
        if (c.type.equals(Channel.LIVE) && url.endsWith(".ts") && !c.id.isEmpty()) {
            if (store.hls() != second) url = url.substring(0, url.length() - 3) + ".m3u8";
            if (url.endsWith(".m3u8")) item.setMimeType(MimeTypes.APPLICATION_M3U8);
        } else if (second || url.contains("m3u8")) {
            item.setMimeType(MimeTypes.APPLICATION_M3U8);
        }
        player.setMediaItem(item.setUri(url).build());
        if (!c.type.equals(Channel.LIVE)) player.seekTo(store.position(c.url));
        player.prepare();
        player.play();
    }

    private void show(String text, boolean temporary) {
        info.removeCallbacks(hideInfo);
        info.setText(text);
        info.setVisibility(View.VISIBLE);
        if (temporary) info.postDelayed(hideInfo, 6000);
    }

    private void savePosition() {
        Channel c = queue.get(index);
        if (player == null || c.type.equals(Channel.LIVE)) return;
        long pos = player.getCurrentPosition(), total = player.getDuration();
        if (player.getPlaybackState() == Player.STATE_ENDED || (total > 0 && pos > total - 60000)) pos = 0;
        if (player.getPlaybackState() != Player.STATE_IDLE) store.setPosition(c.url, pos);
    }

    private void zap(int step) {
        savePosition();
        index = (index + step + queue.size()) % queue.size();
        tune();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (player == null) return super.dispatchKeyEvent(e);
        int k = e.getKeyCode();
        boolean live = queue.get(index).type.equals(Channel.LIVE);
        int step = 0;
        if (k == KeyEvent.KEYCODE_CHANNEL_UP || (live && k == KeyEvent.KEYCODE_DPAD_UP)) step = 1;
        if (k == KeyEvent.KEYCODE_CHANNEL_DOWN || (live && k == KeyEvent.KEYCODE_DPAD_DOWN)) step = -1;
        if (step != 0) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) zap(step);
            return true;
        }
        if (k != KeyEvent.KEYCODE_BACK && view.dispatchKeyEvent(e)) return true;
        return super.dispatchKeyEvent(e);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (player != null) {
            savePosition();
            player.release();
            player = null;
        }
    }
}
