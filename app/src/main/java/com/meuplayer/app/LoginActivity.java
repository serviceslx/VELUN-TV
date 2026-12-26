package com.meuplayer.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;

public class LoginActivity extends Activity {
    private Store store;
    private boolean m3u;
    private EditText server, user, pass;
    private TextView tabXtream, tabM3u, enter, status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        if (store.current() != null) {
            goHome();
            return;
        }

        // Um único cartão no centro: marca à esquerda, formulário à direita.
        LinearLayout card = new LinearLayout(this);
        card.setBackground(Ui.panel(this, 0xE6120D22, 28));
        card.setClipToOutline(true);

        LinearLayout left = Ui.column(this);
        left.setGravity(Gravity.CENTER);
        left.setBackground(Ui.gradient(this, 0, 0xFF2A1257, 0xFF4A0F55));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_velun);
        left.addView(logo, new LinearLayout.LayoutParams(Ui.dp(this, 84), Ui.dp(this, 84)));
        left.addView(Ui.brand(this, 30), Ui.lp(this, -2, -2, 10));
        left.addView(Ui.text(this, "Sua lista, do seu jeito.", 13, Ui.LILAC), Ui.lp(this, -2, -2, 0));
        card.addView(left, new LinearLayout.LayoutParams(0, -1, 4));

        LinearLayout form = Ui.column(this);
        form.setPadding(Ui.dp(this, 24), Ui.dp(this, 18), Ui.dp(this, 24), Ui.dp(this, 14));
        form.addView(Ui.title(this, "Entrar", 22), Ui.lp(this, -2, -2, 4));

        LinearLayout tabs = new LinearLayout(this);
        tabXtream = Ui.button(this, "Xtream");
        tabM3u = Ui.button(this, "Link M3U");
        tabs.addView(tabXtream, weighted());
        tabs.addView(tabM3u, weighted());
        form.addView(tabs);

        server = Ui.field(this, "Endereço do servidor", false);
        user = Ui.field(this, "Usuário", false);
        pass = Ui.field(this, "Senha", true);
        form.addView(server, Ui.lp(this, -1, -2, 4));
        form.addView(user, Ui.lp(this, -1, -2, 4));
        form.addView(pass, Ui.lp(this, -1, -2, 4));

        enter = Ui.button(this, "Conectar");
        enter.setBackground(Ui.focusable(this, 0xFF6D28D9, 14));
        form.addView(enter, Ui.lp(this, -1, -2, 4));

        if (!store.accounts().isEmpty()) {
            TextView saved = Ui.button(this, "Contas salvas");
            form.addView(saved, Ui.lp(this, -1, -2, 4));
            saved.setOnClickListener(v -> pickAccount());
        }
        status = Ui.text(this, "", 13, Ui.LILAC);
        status.setGravity(Gravity.CENTER);
        form.addView(status, Ui.lp(this, -1, -2, 2));
        card.addView(form, new LinearLayout.LayoutParams(0, -2, 6));

        int screen = getResources().getDisplayMetrics().widthPixels;
        int width = Math.min(Ui.dp(this, 700), screen - Ui.dp(this, 40));
        FrameLayout center = new FrameLayout(this);
        center.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 16));
        center.addView(card, new FrameLayout.LayoutParams(width, -2, Gravity.CENTER));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(Ui.background(this));
        scroll.addView(center);
        setContentView(scroll);

        tabXtream.setOnClickListener(v -> setMode(false));
        tabM3u.setOnClickListener(v -> setMode(true));
        enter.setOnClickListener(v -> submit());
        setMode(false);
    }

    private LinearLayout.LayoutParams weighted() {
        LinearLayout.LayoutParams p = Ui.lp(this, 0, -2, 4);
        p.weight = 1;
        return p;
    }

    private void setMode(boolean isM3u) {
        m3u = isM3u;
        tabXtream.setSelected(!m3u);
        tabM3u.setSelected(m3u);
        server.setHint(m3u ? "Cole o link M3U" : "Endereço do servidor");
        user.setVisibility(m3u ? View.GONE : View.VISIBLE);
        pass.setVisibility(m3u ? View.GONE : View.VISIBLE);
    }

    private void pickAccount() {
        List<Store.Account> list = store.accounts();
        String[] names = new String[list.size()];
        for (int i = 0; i < names.length; i++) names[i] = list.get(i).label();
        new AlertDialog.Builder(this)
                .setTitle("Contas salvas")
                .setItems(names, (d, i) -> {
                    store.use(list.get(i));
                    goHome();
                })
                .setNeutralButton("Apagar todas", (d, i) -> {
                    store.removeAll();
                    recreate();
                })
                .show();
    }

    private void submit() {
        String s = server.getText().toString().trim();
        String u = m3u ? "" : user.getText().toString().trim();
        String p = m3u ? "" : pass.getText().toString().trim();
        if (s.isEmpty() || (!m3u && (u.isEmpty() || p.isEmpty()))) {
            status.setText("Preencha todos os campos.");
            return;
        }
        if (m3u && !s.startsWith("http://") && !s.startsWith("https://")) s = "http://" + s;
        Store.Account account = new Store.Account(s, u, p);
        status.setText("Conectando...");
        enter.setEnabled(false);
        Source.clearCache();
        Source.run(() -> Source.check(account), new Source.Done<Boolean>() {
            public void ok(Boolean value) {
                if (isFinishing()) return;
                store.use(account);
                goHome();
            }

            public void fail(String message) {
                status.setText(message);
                enter.setEnabled(true);
            }
        });
    }

    private void goHome() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}
