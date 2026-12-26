package com.meuplayer.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Contas, favoritos e histórico, guardados só no aparelho. */
final class Store {

    static final class Account {
        final String server, user, pass;

        Account(String server, String user, String pass) {
            this.server = server;
            this.user = user;
            this.pass = pass;
        }

        boolean isM3u() { return user.isEmpty(); }

        String id() { return server + "|" + user; }

        String label() {
            String host = server.replaceFirst("^https?://", "").split("[/?]")[0];
            return isM3u() ? "M3U · " + host : user + " · " + host;
        }
    }

    private final SharedPreferences p;

    Store(Context c) {
        p = c.getSharedPreferences("velun", Context.MODE_PRIVATE);
    }

    private JSONArray array(String key) {
        try {
            return new JSONArray(p.getString(key, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private static JSONObject json(Account a) {
        JSONObject o = new JSONObject();
        try {
            o.put("s", a.server).put("u", a.user).put("p", a.pass);
        } catch (JSONException ignored) { }
        return o;
    }

    private static Account account(JSONObject o) {
        return new Account(o.optString("s"), o.optString("u"), o.optString("p"));
    }

    List<Account> accounts() {
        JSONArray a = array("accounts");
        List<Account> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) out.add(account(a.optJSONObject(i)));
        return out;
    }

    /** Salva a conta e passa a usá-la. */
    void use(Account acc) {
        JSONArray a = new JSONArray();
        a.put(json(acc));
        for (Account other : accounts()) if (!other.id().equals(acc.id())) a.put(json(other));
        p.edit().putString("accounts", a.toString()).putBoolean("in", true).apply();
    }

    Account current() {
        List<Account> a = accounts();
        return p.getBoolean("in", false) && !a.isEmpty() ? a.get(0) : null;
    }

    void logout() {
        p.edit().putBoolean("in", false).apply();
    }

    void removeAll() {
        p.edit().clear().apply();
    }

    private static JSONObject json(Channel c) {
        JSONObject o = new JSONObject();
        try {
            o.put("n", c.name).put("g", c.group).put("u", c.url).put("t", c.type).put("i", c.id).put("l", c.logo);
        } catch (JSONException ignored) { }
        return o;
    }

    private static Channel channel(JSONObject o) {
        return new Channel(o.optString("n"), o.optString("g"), o.optString("u"),
                o.optString("t"), o.optString("i"), o.optString("l"));
    }

    private String scoped(String key) {
        Account a = current();
        return key + ":" + (a == null ? "" : a.id());
    }

    List<Channel> favorites() {
        JSONArray a = array(scoped("fav"));
        List<Channel> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) out.add(channel(a.optJSONObject(i)));
        return out;
    }

    /** Devolve true se passou a ser favorito. */
    boolean toggleFavorite(Channel c) {
        JSONArray a = new JSONArray();
        boolean found = false;
        for (Channel f : favorites()) {
            if (f.key().equals(c.key())) found = true;
            else a.put(json(f));
        }
        if (!found) a.put(json(c));
        p.edit().putString(scoped("fav"), a.toString()).apply();
        return !found;
    }

    void setLast(Channel c) {
        p.edit().putString(scoped("last"), json(c).toString()).apply();
    }

    Channel last() {
        String s = p.getString(scoped("last"), null);
        if (s == null) return null;
        try {
            return channel(new JSONObject(s));
        } catch (JSONException e) {
            return null;
        }
    }

    long position(String url) { return p.getLong("pos:" + url, 0); }

    void setPosition(String url, long ms) { p.edit().putLong("pos:" + url, ms).apply(); }

    boolean hls() { return p.getBoolean("hls", false); }

    void setHls(boolean v) { p.edit().putBoolean("hls", v).apply(); }
}
