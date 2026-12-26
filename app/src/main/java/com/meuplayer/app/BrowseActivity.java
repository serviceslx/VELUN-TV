package com.meuplayer.app;

import android.app.Activity;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Categorias à esquerda, itens à direita, busca no topo. */
public class BrowseActivity extends Activity {
    private static final String ALL = "Todos";

    private Store store;
    private Store.Account account;
    private String type, category = ALL;
    private List<Channel> items = new ArrayList<>(), seriesList, shown = new ArrayList<>();
    private final List<String> categories = new ArrayList<>();
    private ListView catView, itemView;
    private EditText search;
    private TextView status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(this);
        account = store.current();
        if (account == null) {
            finish();
            return;
        }
        type = getIntent().getStringExtra("type");

        LinearLayout root = Ui.column(this);
        root.setBackground(Ui.background());
        root.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));

        LinearLayout top = new LinearLayout(this);
        top.addView(Ui.brand(this, 20), Ui.lp(this, -2, -2, 8));
        search = Ui.field(this, "Buscar...", false);
        LinearLayout.LayoutParams sp = Ui.lp(this, 0, -2, 4);
        sp.weight = 1;
        top.addView(search, sp);
        root.addView(top);

        status = Ui.text(this, "Carregando...", 14, Ui.LILAC);
        root.addView(status, Ui.lp(this, -2, -2, 4));

        LinearLayout body = new LinearLayout(this);
        catView = list();
        itemView = list();
        body.addView(catView, new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(0, -1, 2);
        ip.leftMargin = Ui.dp(this, 12);
        body.addView(itemView, ip);
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        catView.setOnItemClickListener((p, v, i, id) -> {
            category = categories.get(i);
            ((BaseAdapter) catView.getAdapter()).notifyDataSetChanged();
            filter();
        });
        itemView.setOnItemClickListener((p, v, i, id) -> open(i));
        itemView.setOnItemLongClickListener((p, v, i, id) -> {
            boolean on = store.toggleFavorite(shown.get(i));
            Toast.makeText(this, on ? "Adicionado aos favoritos" : "Removido dos favoritos",
                    Toast.LENGTH_SHORT).show();
            if (type.equals("fav")) show(store.favorites());
            else filter();
            return true;
        });
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            public void onTextChanged(CharSequence s, int a, int c, int d) { filter(); }
            public void afterTextChanged(Editable s) { }
        });
        if (getIntent().getBooleanExtra("search", false)) search.requestFocus();
        else itemView.requestFocus();

        if (type.equals("fav")) show(store.favorites());
        else load(() -> Source.load(account, type), false);
    }

    private ListView list() {
        ListView v = new ListView(this);
        v.setDivider(null);
        v.setSelector(Ui.focusable(this, 0x00000000, 14));
        v.setDrawSelectorOnTop(false);
        v.setItemsCanFocus(false);
        v.setVerticalScrollBarEnabled(false);
        return v;
    }

    private void load(java.util.concurrent.Callable<List<Channel>> job, boolean episodes) {
        status.setText("Carregando...");
        status.setVisibility(View.VISIBLE);
        Source.run(job, new Source.Done<List<Channel>>() {
            public void ok(List<Channel> value) {
                if (isFinishing()) return;
                if (episodes) seriesList = items;
                show(value);
                itemView.requestFocus();
            }

            public void fail(String message) {
                status.setText(message);
            }
        });
    }

    private void show(List<Channel> list) {
        items = list;
        category = ALL;
        Set<String> names = new LinkedHashSet<>();
        names.add(ALL);
        for (Channel c : list) names.add(c.group);
        categories.clear();
        categories.addAll(names);
        catView.setAdapter(new Rows(true));
        filter();
    }

    private void filter() {
        Locale br = new Locale("pt", "BR");
        String q = search.getText().toString().toLowerCase(br).trim();
        shown = new ArrayList<>();
        for (Channel c : items) {
            // Com texto na busca, procura em todas as categorias.
            boolean inCategory = !q.isEmpty() || category.equals(ALL) || c.group.equals(category);
            if (inCategory && (q.isEmpty() || c.name.toLowerCase(br).contains(q))) shown.add(c);
        }
        itemView.setAdapter(new Rows(false));
        status.setText(type.equals("fav")
                ? "Nenhum favorito. Segure OK (ou o dedo) em um item para adicionar."
                : "Nada encontrado.");
        status.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void open(int i) {
        Channel c = shown.get(i);
        if (c.type.equals(Channel.SERIES)) {
            search.setText("");
            load(() -> Source.episodes(account, c), true);
        } else {
            PlayerActivity.play(this, shown, i);
        }
    }

    @Override
    public void onBackPressed() {
        if (seriesList != null) {
            List<Channel> back = seriesList;
            seriesList = null;
            show(back);
        } else {
            super.onBackPressed();
        }
    }

    private final class Rows extends BaseAdapter {
        private final boolean cats;

        Rows(boolean cats) { this.cats = cats; }

        public int getCount() { return cats ? categories.size() : shown.size(); }
        public Object getItem(int i) { return cats ? categories.get(i) : shown.get(i); }
        public long getItemId(int i) { return i; }

        public View getView(int i, View old, ViewGroup parent) {
            TextView t = old != null ? (TextView) old : Ui.text(BrowseActivity.this, "", 16, Ui.TEXT);
            int h = Ui.dp(BrowseActivity.this, 16);
            t.setPadding(h, h * 3 / 4, h, h * 3 / 4);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            if (cats) {
                String name = categories.get(i);
                t.setText(name);
                t.setTextColor(name.equals(category) ? Ui.LILAC : Ui.MUTED);
            } else {
                t.setText(shown.get(i).name);
            }
            return t;
        }
    }
}
