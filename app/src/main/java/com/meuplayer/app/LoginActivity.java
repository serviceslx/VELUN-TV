package com.meuplayer.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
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

        LinearLayout root = new LinearLayout(this);
        root.setBackground(Ui.background());

        LinearLayout left = Ui.column(this);
        left.setGravity(Gravity.CENTER);
        left.addView(Ui.brand(this, 42));
        TextView slogan = Ui.text(this, "Sua lista, do seu jeito.", 15, Ui.MUTED);
        left.addView(slogan, Ui.lp(this, -2, -2, 8));
        root.addView(left, new LinearLayout.LayoutParams(0, -1, 1));

        LinearLayout form = Ui.column(this);
        form.setPadding(Ui.dp(this, 24), Ui.dp(this, 16), Ui.dp(this, 24), Ui.dp(this, 16));

        LinearLayout tabs = new LinearLayout(this);
        tabXtream = Ui.button(this, "Xtream");
        tabM3u = Ui.button(this, "Link M3U");
        tabs.addView(tabXtream, weighted());
        tabs.addView(tabM3u, weighted());
        form.addView(tabs);

        server = Ui.field(this, "Endereço do servidor", false);
        user = Ui.field(this, "Usuário", false);
        pass = Ui.field(this, "Senha", true);
        form.addView(server, Ui.lp(this, -1, -2, 6));
        form.addView(user, Ui.lp(this, -1, -2, 6));
        form.addView(pass, Ui.lp(this, -1, -2, 6));

        enter = Ui.button(this, "Entrar");
        enter.setBackground(Ui.gradient(this, 26));
        form.addView(enter, Ui.lp(this, -1, -2, 6));

        if (!store.accounts().isEmpty()) {
            TextView saved = Ui.button(this, "Contas salvas");
            form.addView(saved, Ui.lp(this, -1, -2, 6));
            saved.setOnClickListener(v -> pickAccount());
        }
        status = Ui.text(this, "", 14, Ui.LILAC);
        status.setGravity(Gravity.CENTER);
        form.addView(status, Ui.lp(this, -1, -2, 4));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        form.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(form);
        root.addView(scroll, new LinearLayout.LayoutParams(0, -1, 1));
        setContentView(root);

        tabXtream.setOnClickListener(v -> setMode(false));
        tabM3u.setOnClickListener(v -> setMode(true));
        enter.setOnClickListener(v -> submit());
        setMode(false);
    }

    private LinearLayout.LayoutParams weighted() {
        LinearLayout.LayoutParams p = Ui.lp(this, 0, -2, 6);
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
