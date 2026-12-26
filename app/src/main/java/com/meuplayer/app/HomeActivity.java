package com.meuplayer.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import java.util.Collections;

public class HomeActivity extends Activity {
    private Store store;
    private ExoPlayer preview;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
    }

    /** Monta de novo a cada volta, para atualizar o "continuar assistindo". */
    @Override
    protected void onResume() {
        super.onResume();
        Store.Account account = store.current();
        if (account == null) {
            toLogin();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setBackground(Ui.background(this));

        // Menu lateral
        LinearLayout rail = Ui.column(this);
        rail.setPadding(Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14));
        rail.addView(Ui.brand(this, 20), Ui.lp(this, -2, -2, 6));
        TextView search = Ui.button(this, "⌕   Buscar");
        TextView favs = Ui.button(this, "★   Favoritos");
        TextView settings = Ui.button(this, "⚙   Ajustes");
        TextView accounts = Ui.button(this, "⇄   Trocar conta");
        for (TextView t : new TextView[]{search, favs, settings, accounts}) {
            t.setGravity(Gravity.CENTER_VERTICAL);
            rail.addView(t, Ui.lp(this, -1, -2, 4));
        }
        ScrollView railScroll = new ScrollView(this);
        railScroll.setBackgroundColor(0x66000000);
        railScroll.addView(rail);
        root.addView(railScroll, new LinearLayout.LayoutParams(Ui.dp(this, 172), -1));

        LinearLayout main = Ui.column(this);
        main.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 8));
        main.addView(hero(), new LinearLayout.LayoutParams(-1, 0, 11));

        LinearLayout cards = new LinearLayout(this);
        card(cards, "Ao vivo", "Canais e programação", R.drawable.ic_live, 0xFF5B21B6, 0xFF2A1257, Channel.LIVE);
        if (!account.isM3u()) {
            card(cards, "Filmes", "Catálogo completo", R.drawable.ic_movie, 0xFF86198F, 0xFF350F45, Channel.MOVIE);
            card(cards, "Séries", "Temporadas e episódios", R.drawable.ic_series, 0xFF3730A3, 0xFF1B1647, Channel.SERIES);
        }
        LinearLayout.LayoutParams cardsLp = new LinearLayout.LayoutParams(-1, 0, 9);
        cardsLp.topMargin = Ui.dp(this, 8);
        main.addView(cards, cardsLp);
        main.addView(Ui.text(this, account.label(), 11, Ui.MUTED), Ui.lp(this, -2, -2, 3));
        root.addView(main, new LinearLayout.LayoutParams(0, -1, 1));
        setContentView(root);

        search.setOnClickListener(v -> browse(Channel.LIVE, true));
        favs.setOnClickListener(v -> browse("fav", false));
        settings.setOnClickListener(v -> settings());
        accounts.setOnClickListener(v -> {
            store.logout();
            Source.clearCache();
            toLogin();
        });
    }

    /** Destaque com a prévia do último conteúdo assistido. */
    private LinearLayout hero() {
        Channel last = store.last();
        LinearLayout hero = new LinearLayout(this);
        hero.setBackground(Ui.gradient(this, 22, 0xFF2B1456, 0xFF120B22));
        int pad = Ui.dp(this, 14);
        hero.setPadding(pad, pad, pad, pad);

        LinearLayout info = Ui.column(this);
        info.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = Ui.text(this, last == null ? "BEM-VINDO" : "CONTINUAR ASSISTINDO", 11, Ui.LILAC);
        label.setLetterSpacing(0.2f);
        info.addView(label);
        TextView name = Ui.title(this, last == null ? "Escolha o que assistir" : last.name, 22);
        name.setMaxLines(2);
        info.addView(name, Ui.lp(this, -2, -2, 2));
        TextView guide = Ui.text(this, "", 12, Ui.MUTED);
        guide.setMaxLines(3);
        info.addView(guide, Ui.lp(this, -2, -2, 2));
        if (last != null) {
            TextView watch = Ui.button(this, "▶  Assistir");
            info.addView(watch, Ui.lp(this, -2, -2, 4));
            watch.setOnClickListener(v -> PlayerActivity.play(this, Collections.singletonList(last), 0));
            watch.requestFocus();
        }
        hero.addView(info, new LinearLayout.LayoutParams(0, -1, 4));

        FrameLayout screen = new FrameLayout(this);
        screen.setBackground(Ui.panel(this, 0xFF000000, 16));
        screen.setClipToOutline(true);
        if (last == null) {
            ImageView logo = new ImageView(this);
            logo.setImageResource(R.drawable.ic_velun);
            screen.addView(logo, new FrameLayout.LayoutParams(Ui.dp(this, 90), Ui.dp(this, 90), Gravity.CENTER));
        } else {
            Images.Art art = new Images.Art(this);
            art.set(last.name, last.logo, false);
            screen.addView(art, new FrameLayout.LayoutParams(-1, -1));
            if (last.type.equals(Channel.LIVE)) {
                PlayerView video = new PlayerView(this);
                video.setUseController(false);
                video.setFocusable(false);
                screen.addView(video, new FrameLayout.LayoutParams(-1, -1));
                preview = Players.create(this);
                preview.setVolume(0f);
                video.setPlayer(preview);
                preview.setMediaItem(Players.item(last, store.hls(), false));
                preview.prepare();
                preview.play();
                loadGuide(last, guide);
            }
            screen.setOnClickListener(v -> PlayerActivity.play(this, Collections.singletonList(last), 0));
        }
        hero.addView(screen, new LinearLayout.LayoutParams(0, -1, 5));
        return hero;
    }

    private void loadGuide(Channel c, TextView into) {
        Store.Account a = store.current();
        if (a == null || a.isM3u() || c.id.isEmpty()) return;
        Source.run(() -> Source.guide(a, c.id), new Source.Done<String>() {
            public void ok(String text) { into.setText(text); }
            public void fail(String message) { }
        });
    }

    private void card(LinearLayout row, String title, String sub, int icon, int from, int to, String type) {
        LinearLayout box = Ui.column(this);
        box.setGravity(Gravity.CENTER);
        GradientDrawable lit = Ui.gradient(this, 22);
        lit.setStroke(Ui.dp(this, 3), Ui.LILAC);
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_pressed}, lit);
        bg.addState(new int[]{android.R.attr.state_focused}, lit);
        bg.addState(new int[]{}, Ui.gradient(this, 22, from, to));
        box.setBackground(bg);
        box.setFocusable(true);
        box.setClickable(true);
        Ui.grow(box);
        ImageView image = new ImageView(this);
        image.setImageResource(icon);
        box.addView(image, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        box.addView(Ui.title(this, title, 19), Ui.lp(this, -2, -2, 3));
        box.addView(Ui.text(this, sub, 11, Ui.LILAC), Ui.lp(this, -2, -2, 0));
        box.setOnClickListener(v -> browse(type, false));
        LinearLayout.LayoutParams p = Ui.lp(this, 0, -1, 5);
        p.weight = 1;
        row.addView(box, p);
    }

    private void browse(String type, boolean search) {
        startActivity(new Intent(this, BrowseActivity.class)
                .putExtra("type", type).putExtra("search", search));
    }

    private void settings() {
        String format = store.hls() ? "Formato ao vivo: HLS (m3u8)" : "Formato ao vivo: MPEG-TS";
        String[] options = {format, "Atualizar listas", "Sobre"};
        new AlertDialog.Builder(this)
                .setTitle("Ajustes")
                .setItems(options, (d, i) -> {
                    if (i == 0) {
                        store.setHls(!store.hls());
                        settings();
                    } else if (i == 1) {
                        Source.clearCache();
                    } else {
                        new AlertDialog.Builder(this)
                                .setTitle("VELUN TV 1.1")
                                .setMessage("Player de listas M3U e Xtream. O app não fornece canais.")
                                .setPositiveButton("OK", null)
                                .show();
                    }
                })
                .show();
    }

    /** Solta a prévia antes da tela cheia: muitos provedores limitam as conexões. */
    @Override
    protected void onPause() {
        super.onPause();
        if (preview != null) {
            preview.release();
            preview = null;
        }
    }

    private void toLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
