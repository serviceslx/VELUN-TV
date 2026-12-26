package com.meuplayer.app;

import android.app.Activity;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Categorias à esquerda, grade com logos ou capas à direita. */
public class BrowseActivity extends Activity {
    private static final String ALL = "Todos", FAV = "★ Favoritos";

    private Store store;
    private Store.Account account;
    private String type, category = ALL;
    private List<Channel> items = new ArrayList<>(), seriesList, shown = new ArrayList<>(),
            favorites = new ArrayList<>();
    private final List<String> categories = new ArrayList<>();
    private final Map<String, Integer> counts = new LinkedHashMap<>();
    private ListView catView;
    private GridView grid;
    private EditText search;
    private TextView status, heading;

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
        favorites = store.favorites();

        LinearLayout root = Ui.column(this);
        root.setBackground(Ui.background(this));
        root.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.brand(this, 18), Ui.lp(this, -2, -2, 6));
        String section = type.equals(Channel.MOVIE) ? "Filmes" : type.equals(Channel.SERIES) ? "Séries"
                : type.equals("fav") ? "Favoritos" : "Ao vivo";
        heading = Ui.title(this, section, 17);
        top.addView(heading, Ui.lp(this, -2, -2, 10));
        View space = new View(this);
        top.addView(space, new LinearLayout.LayoutParams(0, 1, 1));
        search = Ui.field(this, "⌕  Buscar", false);
        top.addView(search, new LinearLayout.LayoutParams(Ui.dp(this, 260), -2));
        root.addView(top);

        status = Ui.text(this, "Carregando...", 14, Ui.LILAC);
        root.addView(status, Ui.lp(this, -2, -2, 4));

        LinearLayout body = new LinearLayout(this);
        catView = new ListView(this);
        catView.setDivider(null);
        catView.setSelector(Ui.outline(this, 12));
        catView.setDrawSelectorOnTop(true);
        catView.setVerticalScrollBarEnabled(false);
        catView.setBackground(Ui.panel(this, 0x99120D22, 16));
        int pad = Ui.dp(this, 6);
        catView.setPadding(pad, pad, pad, pad);
        body.addView(catView, new LinearLayout.LayoutParams(Ui.dp(this, 210), -1));

        grid = new GridView(this);
        int width = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 250);
        grid.setNumColumns(Math.max(2, width / Ui.dp(this, poster() ? 120 : 140)));
        grid.setHorizontalSpacing(Ui.dp(this, 8));
        grid.setVerticalSpacing(Ui.dp(this, 8));
        grid.setSelector(Ui.outline(this, 16));
        grid.setDrawSelectorOnTop(true);
        grid.setVerticalScrollBarEnabled(false);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, -1, 1);
        gp.leftMargin = Ui.dp(this, 10);
        body.addView(grid, gp);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, 0, 1);
        bp.topMargin = Ui.dp(this, 6);
        root.addView(body, bp);
        setContentView(root);

        catView.setOnItemClickListener((p, v, i, id) -> {
            category = categories.get(i);
            ((BaseAdapter) catView.getAdapter()).notifyDataSetChanged();
            filter();
        });
        grid.setOnItemClickListener((p, v, i, id) -> open(i));
        grid.setOnItemLongClickListener((p, v, i, id) -> {
            boolean on = store.toggleFavorite(shown.get(i));
            favorites = store.favorites();
            Toast.makeText(this, on ? "Adicionado aos favoritos" : "Removido dos favoritos",
                    Toast.LENGTH_SHORT).show();
            if (type.equals("fav")) show(favorites);
            else if (category.equals(FAV)) filter();
            return true;
        });
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            public void onTextChanged(CharSequence s, int a, int c, int d) { filter(); }
            public void afterTextChanged(Editable s) { }
        });
        if (getIntent().getBooleanExtra("search", false)) search.requestFocus();
        else grid.requestFocus();

        if (type.equals("fav")) show(favorites);
        else load(() -> Source.load(account, type), false);
    }

    private boolean poster() {
        return Channel.MOVIE.equals(type) || Channel.SERIES.equals(type);
    }

    private void load(java.util.concurrent.Callable<List<Channel>> job, boolean episodes) {
        status.setText("Carregando...");
        status.setVisibility(View.VISIBLE);
        Source.run(job, new Source.Done<List<Channel>>() {
            public void ok(List<Channel> value) {
                if (isFinishing()) return;
                if (episodes) seriesList = items;
                show(value);
                grid.requestFocus();
            }

            public void fail(String message) {
                status.setText(message);
            }
        });
    }

    private void show(List<Channel> list) {
        items = list;
        category = ALL;
        counts.clear();
        counts.put(ALL, list.size());
        for (Channel c : list) {
            Integer n = counts.get(c.group);
            counts.put(c.group, n == null ? 1 : n + 1);
        }
        categories.clear();
        categories.addAll(counts.keySet());
        if (!type.equals("fav") && seriesList == null) categories.add(0, FAV);
        catView.setAdapter(new Categories());
        filter();
    }

    private void filter() {
        Locale br = new Locale("pt", "BR");
        String q = search.getText().toString().toLowerCase(br).trim();
        List<Channel> source = items;
        if (category.equals(FAV) && q.isEmpty()) {
            source = new ArrayList<>();
            for (Channel f : favorites) if (f.type.equals(type)) source.add(f);
        }
        shown = new ArrayList<>();
        for (Channel c : source) {
            // Com texto na busca, procura em todas as categorias.
            boolean inCategory = !q.isEmpty() || category.equals(ALL) || category.equals(FAV)
                    || c.group.equals(category);
            if (inCategory && (q.isEmpty() || c.name.toLowerCase(br).contains(q))) shown.add(c);
        }
        grid.setAdapter(new Tiles());
        status.setText(type.equals("fav") || category.equals(FAV)
                ? "Nenhum favorito. Segure OK (ou o dedo) em um item para adicionar."
                : "Nada encontrado.");
        status.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void open(int i) {
        Channel c = shown.get(i);
        if (c.type.equals(Channel.SERIES)) {
            seriesList = null;
            search.setText("");
            heading.setText(c.name);
            heading.setMaxWidth(Ui.dp(this, 260));
            heading.setSingleLine(true);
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
            heading.setText(type.equals("fav") ? "Favoritos" : "Séries");
            show(back);
        } else {
            super.onBackPressed();
        }
    }

    private final class Categories extends BaseAdapter {
        public int getCount() { return categories.size(); }
        public Object getItem(int i) { return categories.get(i); }
        public long getItemId(int i) { return i; }

        public View getView(int i, View old, ViewGroup parent) {
            TextView t = old != null ? (TextView) old : Ui.text(BrowseActivity.this, "", 13, Ui.TEXT);
            int h = Ui.dp(BrowseActivity.this, 12);
            t.setPadding(h, h * 3 / 4, h, h * 3 / 4);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            String name = categories.get(i);
            Integer n = counts.get(name);
            t.setText(n == null ? name : name + "  (" + n + ")");
            boolean on = name.equals(category);
            t.setTextColor(on ? Ui.TEXT : Ui.MUTED);
            t.setBackground(on ? Ui.gradient(BrowseActivity.this, 12) : null);
            return t;
        }
    }

    private final class Tiles extends BaseAdapter {
        public int getCount() { return shown.size(); }
        public Object getItem(int i) { return shown.get(i); }
        public long getItemId(int i) { return i; }

        public View getView(int i, View old, ViewGroup parent) {
            LinearLayout tile = (LinearLayout) old;
            if (tile == null) {
                tile = Ui.column(BrowseActivity.this);
                tile.setBackground(Ui.panel(BrowseActivity.this, Ui.CARD, 16));
                int pad = Ui.dp(BrowseActivity.this, 6);
                tile.setPadding(pad, pad, pad, pad);
                tile.addView(new Images.Art(BrowseActivity.this), new LinearLayout.LayoutParams(-1,
                        Ui.dp(BrowseActivity.this, poster() ? 160 : 78)));
                TextView name = Ui.text(BrowseActivity.this, "", 12, Ui.TEXT);
                name.setGravity(Gravity.CENTER);
                name.setLines(2);
                name.setEllipsize(TextUtils.TruncateAt.END);
                tile.addView(name, Ui.lp(BrowseActivity.this, -1, -2, 3));
                tile.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            }
            Channel c = shown.get(i);
            ((Images.Art) tile.getChildAt(0)).set(c.name, c.logo, poster());
            ((TextView) tile.getChildAt(1)).setText(c.name);
            return tile;
        }
    }
}
