package com.meuplayer.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.TrackSelectionParameters;
import androidx.media3.common.Tracks;
import androidx.media3.common.VideoSize;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.AspectRatioFrameLayout;
import androidx.media3.ui.PlayerView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
    private LinearLayout top, bottom, timeline;
    private Images.Art art;
    private TextView title, details, playButton, sizeButton, time, message;
    private ProgressBar progress;
    private boolean retried;
    private int resize;
    private String guide = "";

    private final Runnable hide = this::hideControls;
    private final Runnable tick = new Runnable() {
        public void run() {
            updateTime();
            bottom.postDelayed(this, 1000);
        }
    };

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
        view.setUseController(false);
        view.setFocusable(false);
        view.setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS);
        root.addView(view);

        View touch = new View(this);
        touch.setOnClickListener(v -> {
            if (bottom.getVisibility() == View.VISIBLE) hideControls();
            else showControls();
        });
        root.addView(touch);

        int pad = Ui.dp(this, 14);
        top = new LinearLayout(this);
        top.setBackground(Ui.panel(this, 0xE6120D22, 18));
        top.setPadding(pad, pad, pad, pad);
        art = new Images.Art(this);
        top.addView(art, new LinearLayout.LayoutParams(Ui.dp(this, 72), Ui.dp(this, 52)));
        LinearLayout texts = Ui.column(this);
        title = Ui.title(this, "", 18);
        details = Ui.text(this, "", 12, Ui.MUTED);
        texts.addView(title);
        texts.addView(details);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.leftMargin = pad;
        top.addView(texts, tp);
        FrameLayout.LayoutParams topLp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        topLp.setMargins(pad, pad, pad, pad);
        root.addView(top, topLp);

        bottom = Ui.column(this);
        bottom.setBackground(Ui.panel(this, 0xE6120D22, 22));
        bottom.setPadding(pad, Ui.dp(this, 8), pad, Ui.dp(this, 8));

        timeline = new LinearLayout(this);
        timeline.setGravity(Gravity.CENTER_VERTICAL);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(1000);
        timeline.addView(progress, new LinearLayout.LayoutParams(0, -2, 1));
        time = Ui.text(this, "", 12, Ui.LILAC);
        timeline.addView(time, Ui.lp(this, -2, -2, 8));
        bottom.addView(timeline);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.CENTER);
        control(buttons, "⏮  Anterior", v -> zap(-1));
        TextView back = control(buttons, "−10s", v -> seek(-10000));
        playButton = control(buttons, "❚❚  Pausar", v -> toggle());
        TextView forward = control(buttons, "+10s", v -> seek(10000));
        control(buttons, "Próximo  ⏭", v -> zap(1));
        control(buttons, "Qualidade", v -> quality());
        sizeButton = control(buttons, "Tela: ajustar", v -> resize());
        back.setTag("vod");
        forward.setTag("vod");
        bottom.addView(buttons);
        FrameLayout.LayoutParams bottomLp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        bottomLp.setMargins(pad, pad, pad, pad);
        root.addView(bottom, bottomLp);

        message = Ui.text(this, "", 15, Ui.TEXT);
        message.setBackground(Ui.panel(this, 0xF2120D22, 18));
        message.setPadding(pad, pad, pad, pad);
        message.setGravity(Gravity.CENTER);
        message.setVisibility(View.GONE);
        root.addView(message, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        setContentView(root);
        fillQueue();
    }

    private TextView control(LinearLayout row, String label, View.OnClickListener action) {
        TextView t = Ui.button(this, label);
        t.setTextSize(13);
        t.setSingleLine(true);
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        t.setOnClickListener(v -> {
            action.onClick(v);
            keepVisible();
        });
        row.addView(t, Ui.lp(this, -2, -2, 4));
        return t;
    }

    /** Vindo do "continuar assistindo" há um só canal; busca os vizinhos para trocar. */
    private void fillQueue() {
        Store.Account a = store.current();
        Channel c = queue.get(index);
        if (queue.size() > 1 || a == null || !c.type.equals(Channel.LIVE)) return;
        Source.run(() -> Source.load(a, Channel.LIVE), new Source.Done<List<Channel>>() {
            public void ok(List<Channel> all) {
                if (queue.size() > 1) return;
                List<Channel> same = new ArrayList<>();
                int at = -1;
                for (Channel x : all) {
                    if (!x.group.equals(c.group)) continue;
                    if (x.url.equals(c.url)) at = same.size();
                    same.add(x);
                }
                if (at >= 0) {
                    queue = same;
                    index = at;
                }
            }

            public void fail(String m) { }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (store == null) return;
        player = Players.create(this);
        view.setPlayer(player);
        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(PlaybackException error) {
                if (!retried) {
                    retried = true;
                    start(true);
                } else {
                    message.setText("Não foi possível abrir este conteúdo.\nCódigo: " + error.getErrorCodeName());
                    message.setVisibility(View.VISIBLE);
                    showControls();
                }
            }

            @Override
            public void onVideoSizeChanged(VideoSize size) {
                updateDetails();
            }

            @Override
            public void onIsPlayingChanged(boolean playing) {
                playButton.setText(player != null && player.getPlayWhenReady() ? "❚❚  Pausar" : "▶  Tocar");
            }
        });
        tune();
        bottom.post(tick);
    }

    private void tune() {
        retried = false;
        guide = "";
        message.setVisibility(View.GONE);
        Channel c = queue.get(index);
        store.setLast(c);
        title.setText(c.name);
        art.set(c.name, c.logo, false);
        // Um ajuste de qualidade vale só para o canal em que foi escolhido.
        player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_VIDEO).setForceHighestSupportedBitrate(false).build());
        boolean live = c.type.equals(Channel.LIVE);
        timeline.setVisibility(live ? View.GONE : View.VISIBLE);
        LinearLayout buttons = (LinearLayout) bottom.getChildAt(1);
        for (int i = 0; i < buttons.getChildCount(); i++) {
            View b = buttons.getChildAt(i);
            if ("vod".equals(b.getTag())) b.setVisibility(live ? View.GONE : View.VISIBLE);
        }
        start(false);
        updateDetails();
        showControls();

        Store.Account a = store.current();
        if (live && a != null && !a.isM3u() && !c.id.isEmpty()) {
            Source.run(() -> Source.guide(a, c.id), new Source.Done<String>() {
                public void ok(String text) {
                    if (queue.get(index) == c) {
                        guide = text;
                        updateDetails();
                    }
                }

                public void fail(String m) { }
            });
        }
    }

    private void start(boolean second) {
        Channel c = queue.get(index);
        player.setMediaItem(Players.item(c, store.hls(), second));
        if (!c.type.equals(Channel.LIVE)) player.seekTo(store.position(c.url));
        player.prepare();
        player.play();
    }

    private void updateDetails() {
        String s = "";
        if (player != null) {
            int h = player.getVideoSize().height;
            if (h > 0) s = "Imagem recebida: " + h + "p";
        }
        if (!guide.isEmpty()) s = s.isEmpty() ? guide : s + "\n" + guide;
        details.setText(s);
    }

    private static String clock(long ms) {
        long s = Math.max(0, ms / 1000);
        return String.format(Locale.US, "%d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60);
    }

    private void updateTime() {
        if (player == null) return;
        long total = player.getDuration();
        if (total <= 0) return;
        long pos = player.getCurrentPosition();
        progress.setProgress((int) (pos * 1000 / total));
        time.setText(clock(pos) + " / " + clock(total));
    }

    private void showControls() {
        boolean wasHidden = bottom.getVisibility() != View.VISIBLE;
        top.setVisibility(View.VISIBLE);
        bottom.setVisibility(View.VISIBLE);
        if (wasHidden || !bottom.hasFocus()) playButton.requestFocus();
        keepVisible();
    }

    private void hideControls() {
        top.setVisibility(View.GONE);
        bottom.setVisibility(View.GONE);
    }

    private void keepVisible() {
        bottom.removeCallbacks(hide);
        bottom.postDelayed(hide, 6000);
    }

    private void toggle() {
        if (player == null) return;
        if (player.getPlayWhenReady()) player.pause();
        else player.play();
        playButton.setText(player.getPlayWhenReady() ? "❚❚  Pausar" : "▶  Tocar");
    }

    private void seek(long ms) {
        if (player == null) return;
        player.seekTo(Math.max(0, player.getCurrentPosition() + ms));
        updateTime();
    }

    private void resize() {
        resize = (resize + 1) % 3;
        int[] modes = {AspectRatioFrameLayout.RESIZE_MODE_FIT, AspectRatioFrameLayout.RESIZE_MODE_FILL,
                AspectRatioFrameLayout.RESIZE_MODE_ZOOM};
        String[] names = {"Tela: ajustar", "Tela: esticar", "Tela: zoom"};
        view.setResizeMode(modes[resize]);
        sizeButton.setText(names[resize]);
    }

    /** Nome sem a marca de qualidade, para achar as versões do mesmo canal. */
    static String baseName(String name) {
        return name.toUpperCase(Locale.ROOT)
                .replaceAll("\\b(4K|UHD|FHD|HD|SD|H265|HEVC|1080P|720P)\\b", "")
                .replaceAll("[^\\p{L}\\p{N}+]", "");
    }

    private void quality() {
        Store.Account a = store.current();
        Channel c = queue.get(index);
        if (a == null || !c.type.equals(Channel.LIVE)) {
            qualityDialog(new ArrayList<>());
            return;
        }
        Source.run(() -> Source.load(a, Channel.LIVE), new Source.Done<List<Channel>>() {
            public void ok(List<Channel> all) {
                List<Channel> versions = new ArrayList<>();
                String base = baseName(c.name);
                for (Channel x : all) {
                    if (!base.isEmpty() && !x.url.equals(c.url) && baseName(x.name).equals(base)) versions.add(x);
                }
                if (!isFinishing() && queue.get(index) == c) qualityDialog(versions);
            }

            public void fail(String m) {
                if (!isFinishing()) qualityDialog(new ArrayList<>());
            }
        });
    }

    /** Lista as resoluções do próprio sinal e as outras versões do canal. */
    private void qualityDialog(List<Channel> versions) {
        if (player == null) return;
        List<String> names = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        for (Tracks.Group g : player.getCurrentTracks().getGroups()) {
            if (g.getType() != C.TRACK_TYPE_VIDEO || g.length < 2) continue;
            for (int i = 0; i < g.length; i++) {
                if (!g.isTrackSupported(i)) continue;
                Format f = g.getTrackFormat(i);
                if (f.height <= 0) continue;
                int track = i;
                names.add("Fixar em " + f.height + "p");
                actions.add(() -> {
                    TrackSelectionParameters p = player.getTrackSelectionParameters().buildUpon()
                            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                            .addOverride(new TrackSelectionOverride(g.getMediaTrackGroup(), track))
                            .build();
                    player.setTrackSelectionParameters(p);
                });
            }
        }
        for (Channel v : versions) {
            names.add("Mudar para: " + v.name);
            actions.add(() -> {
                queue.set(index, v);
                tune();
            });
        }
        if (names.isEmpty()) {
            Toast.makeText(this, "O provedor enviou só uma qualidade deste conteúdo.", Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Qualidade")
                .setItems(names.toArray(new String[0]), (d, i) -> {
                    if (player != null) actions.get(i).run();
                })
                .show();
    }

    private void savePosition() {
        Channel c = queue.get(index);
        if (player == null || c.type.equals(Channel.LIVE)) return;
        long pos = player.getCurrentPosition(), total = player.getDuration();
        if (player.getPlaybackState() == Player.STATE_ENDED || (total > 0 && pos > total - 60000)) pos = 0;
        if (player.getPlaybackState() != Player.STATE_IDLE) store.setPosition(c.url, pos);
    }

    private void zap(int step) {
        if (player == null) return;
        if (queue.size() < 2) {
            Toast.makeText(this, "Não há outro item nesta lista.", Toast.LENGTH_SHORT).show();
            return;
        }
        savePosition();
        index = (index + step + queue.size()) % queue.size();
        tune();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (player == null) return super.dispatchKeyEvent(e);
        int k = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        boolean first = down && e.getRepeatCount() == 0;
        boolean visible = bottom.getVisibility() == View.VISIBLE;
        boolean live = queue.get(index).type.equals(Channel.LIVE);

        if (k == KeyEvent.KEYCODE_CHANNEL_UP || k == KeyEvent.KEYCODE_MEDIA_NEXT
                || (!visible && live && k == KeyEvent.KEYCODE_DPAD_UP)) {
            if (first) zap(1);
            return true;
        }
        if (k == KeyEvent.KEYCODE_CHANNEL_DOWN || k == KeyEvent.KEYCODE_MEDIA_PREVIOUS
                || (!visible && live && k == KeyEvent.KEYCODE_DPAD_DOWN)) {
            if (first) zap(-1);
            return true;
        }
        if (k == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
            if (first) toggle();
            return true;
        }
        boolean arrow = k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_DPAD_RIGHT
                || k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_DPAD_DOWN;
        boolean ok = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER;
        if (!visible && (arrow || ok)) {
            if (first) showControls();
            return true;
        }
        if (visible && k == KeyEvent.KEYCODE_BACK) {
            if (!down) hideControls();
            return true;
        }
        if (visible) keepVisible();
        return super.dispatchKeyEvent(e);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (player != null) {
            bottom.removeCallbacks(tick);
            savePosition();
            player.release();
            player = null;
        }
    }
}
