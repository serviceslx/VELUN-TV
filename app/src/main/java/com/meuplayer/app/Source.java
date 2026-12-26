package com.meuplayer.app;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Baixa o conteúdo de uma lista M3U ou de um servidor Xtream. */
final class Source {

    interface Done<T> {
        void ok(T value);
        void fail(String message);
    }

    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<String, List<Channel>> CACHE = new HashMap<>();

    /** Roda o trabalho fora da tela e devolve o resultado nela. */
    static <T> void run(Callable<T> job, Done<T> done) {
        POOL.execute(() -> {
            try {
                T value = job.call();
                MAIN.post(() -> done.ok(value));
            } catch (Exception e) {
                // Não mostra a mensagem técnica: ela pode conter o link com a senha.
                String m = e instanceof Friendly ? e.getMessage()
                        : "Não foi possível conectar. Confira o endereço e a internet.";
                MAIN.post(() -> done.fail(m));
            }
        });
    }

    private static final class Friendly extends IOException {
        Friendly(String m) { super(m); }
    }

    static synchronized void clearCache() {
        CACHE.clear();
    }

    private static synchronized List<Channel> cached(String key) {
        return CACHE.get(key);
    }

    private static synchronized void keep(String key, List<Channel> list) {
        CACHE.put(key, list);
    }

    static String host(String server) {
        String h = server.trim().replaceAll("/+$", "");
        if (!h.startsWith("http://") && !h.startsWith("https://")) h = "http://" + h;
        return h;
    }

    private static String api(Store.Account a) {
        return host(a.server) + "/player_api.php?username=" + Uri.encode(a.user)
                + "&password=" + Uri.encode(a.pass);
    }

    /** Confere o login antes de salvar a conta. */
    static boolean check(Store.Account a) throws Exception {
        if (a.isM3u()) {
            load(a, Channel.LIVE);
            return true;
        }
        JSONObject info = new JSONObject(text(api(a))).optJSONObject("user_info");
        if (info == null || info.optInt("auth") != 1) throw new Friendly("Usuário ou senha recusados.");
        return true;
    }

    static List<Channel> load(Store.Account a, String type) throws Exception {
        String key = a.id() + type;
        List<Channel> hit = cached(key);
        if (hit != null) return hit;

        List<Channel> out;
        if (a.isM3u()) {
            if (!type.equals(Channel.LIVE)) return new ArrayList<>();
            try (BufferedReader in = open(a.server.trim())) {
                out = M3uParser.parse(in);
            }
            if (out.isEmpty()) throw new Friendly("Nenhum canal encontrado nesse link.");
        } else {
            out = xtream(a, type);
        }
        keep(key, out);
        return out;
    }

    private static List<Channel> xtream(Store.Account a, String type) throws Exception {
        String catAction, listAction;
        if (type.equals(Channel.MOVIE)) {
            catAction = "get_vod_categories";
            listAction = "get_vod_streams";
        } else if (type.equals(Channel.SERIES)) {
            catAction = "get_series_categories";
            listAction = "get_series";
        } else {
            catAction = "get_live_categories";
            listAction = "get_live_streams";
        }

        Map<String, String> groups = new HashMap<>();
        JSONArray cats = new JSONArray(text(api(a) + "&action=" + catAction));
        for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.getJSONObject(i);
            groups.put(c.optString("category_id"), c.optString("category_name"));
        }

        String base = host(a.server);
        String cred = "/" + Uri.encode(a.user) + "/" + Uri.encode(a.pass) + "/";
        List<Channel> out = new ArrayList<>();
        JSONArray items = new JSONArray(text(api(a) + "&action=" + listAction));
        for (int i = 0; i < items.length(); i++) {
            JSONObject s = items.getJSONObject(i);
            String group = groups.get(s.optString("category_id"));
            if (group == null) group = "Sem categoria";
            String id, url;
            if (type.equals(Channel.SERIES)) {
                id = s.optString("series_id");
                url = "";
            } else if (type.equals(Channel.MOVIE)) {
                id = s.optString("stream_id");
                url = base + "/movie" + cred + id + "." + s.optString("container_extension", "mp4");
            } else {
                id = s.optString("stream_id");
                url = base + "/live" + cred + id + ".ts";
            }
            String logo = s.optString(type.equals(Channel.SERIES) ? "cover" : "stream_icon");
            out.add(new Channel(s.optString("name"), group, url, type, id, logo));
        }
        return out;
    }

    static List<Channel> episodes(Store.Account a, Channel series) throws Exception {
        JSONObject seasons = new JSONObject(text(api(a) + "&action=get_series_info&series_id=" + series.id))
                .optJSONObject("episodes");
        if (seasons == null) throw new Friendly("Essa série não tem episódios disponíveis.");
        List<String> keys = new ArrayList<>();
        for (Iterator<String> it = seasons.keys(); it.hasNext(); ) keys.add(it.next());
        keys.sort((x, y) -> Integer.compare(number(x), number(y)));

        String base = host(a.server) + "/series/" + Uri.encode(a.user) + "/" + Uri.encode(a.pass) + "/";
        List<Channel> out = new ArrayList<>();
        for (String season : keys) {
            JSONArray eps = seasons.getJSONArray(season);
            for (int i = 0; i < eps.length(); i++) {
                JSONObject e = eps.getJSONObject(i);
                String id = e.optString("id");
                out.add(new Channel(e.optString("title", "Episódio " + (i + 1)), "Temporada " + season,
                        base + id + "." + e.optString("container_extension", "mp4"), Channel.EPISODE, id, series.logo));
            }
        }
        return out;
    }

    private static int number(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Programação atual e próximas de um canal (só Xtream). */
    static String guide(Store.Account a, String streamId) throws Exception {
        JSONArray list = new JSONObject(text(api(a) + "&action=get_short_epg&limit=3&stream_id=" + streamId))
                .optJSONArray("epg_listings");
        if (list == null) return "";
        SimpleDateFormat hour = new SimpleDateFormat("HH:mm", new Locale("pt", "BR"));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < list.length(); i++) {
            JSONObject p = list.getJSONObject(i);
            String title = new String(Base64.decode(p.optString("title"), Base64.DEFAULT), StandardCharsets.UTF_8);
            long start = p.optLong("start_timestamp") * 1000;
            if (b.length() > 0) b.append('\n');
            if (start > 0) b.append(hour.format(new Date(start))).append("  ");
            b.append(title);
        }
        return b.toString();
    }

    private static BufferedReader open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(60000);
        c.setRequestProperty("User-Agent", "VelunTV/1.0");
        int code = c.getResponseCode();
        if (code != 200) throw new Friendly("O servidor respondeu com erro " + code + ".");
        return new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
    }

    private static String text(String url) throws IOException {
        try (BufferedReader in = open(url)) {
            StringBuilder b = new StringBuilder();
            char[] buf = new char[8192];
            int n;
            while ((n = in.read(buf)) != -1) b.append(buf, 0, n);
            return b.toString();
        }
    }
}
