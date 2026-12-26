package com.meuplayer.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Collections;

public class HomeActivity extends Activity {
    private Store store;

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
        root.setBackground(Ui.background());

        // Menu lateral
        LinearLayout rail = Ui.column(this);
        rail.setPadding(Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16));
        rail.addView(Ui.brand(this, 22), Ui.lp(this, -2, -2, 6));
        TextView search = Ui.button(this, "Buscar");
        TextView favs = Ui.button(this, "Favoritos");
        TextView settings = Ui.button(this, "Ajustes");
        TextView accounts = Ui.button(this, "Trocar conta");
        for (TextView t : new TextView[]{search, favs, settings, accounts}) {
            rail.addView(t, Ui.lp(this, -1, -2, 5));
        }
        ScrollView railScroll = new ScrollView(this);
        railScroll.setBackgroundColor(0x66000000);
        railScroll.addView(rail);
        root.addView(railScroll, new LinearLayout.LayoutParams(Ui.dp(this, 180), -1));

        LinearLayout main = Ui.column(this);
        main.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16));

        // Destaque: continuar assistindo
        Channel last = store.last();
        TextView hero = Ui.button(this, last == null
                ? "Bem-vindo à VELUN TV\nEscolha o que assistir"
                : "▶  Continuar assistindo\n" + last.name);
        hero.setTextSize(20);
        hero.setMaxLines(3);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setBackground(Ui.focusable(this, Ui.BG_GLOW, 24));
        if (last != null) {
            hero.setOnClickListener(v -> PlayerActivity.play(this, Collections.singletonList(last), 0));
        }
        main.addView(hero, new LinearLayout.LayoutParams(-1, 0, 2));

        LinearLayout cards = new LinearLayout(this);
        card(cards, "AO VIVO", "Canais e guia", Channel.LIVE);
        if (!account.isM3u()) {
            card(cards, "FILMES", "Catálogo", Channel.MOVIE);
            card(cards, "SÉRIES", "Temporadas", Channel.SERIES);
        }
        LinearLayout.LayoutParams cardsLp = new LinearLayout.LayoutParams(-1, 0, 3);
        cardsLp.topMargin = Ui.dp(this, 10);
        main.addView(cards, cardsLp);
        main.addView(Ui.text(this, account.label(), 12, Ui.MUTED), Ui.lp(this, -2, -2, 4));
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

    private void card(LinearLayout row, String title, String sub, String type) {
        TextView t = Ui.button(this, title + "\n" + sub);
        t.setTextSize(20);
        t.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        t.setGravity(Gravity.BOTTOM);
        t.setBackground(Ui.focusable(this, Ui.CARD, 24));
        t.setOnClickListener(v -> browse(type, false));
        LinearLayout.LayoutParams p = Ui.lp(this, 0, -1, 6);
        p.weight = 1;
        row.addView(t, p);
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
                                .setTitle("VELUN TV 1.0")
                                .setMessage("Player de listas M3U e Xtream. O app não fornece canais.")
                                .setPositiveButton("OK", null)
                                .show();
                    }
                })
                .show();
    }

    private void toLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
