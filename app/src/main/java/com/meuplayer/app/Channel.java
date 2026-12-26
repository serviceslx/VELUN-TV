package com.meuplayer.app;

/** Um item da lista: canal, filme, série ou episódio. */
public final class Channel {
    public static final String LIVE = "live", MOVIE = "movie", SERIES = "series", EPISODE = "episode";

    public final String name, group, url, type, id, logo;

    public Channel(String name, String group, String url) {
        this(name, group, url, LIVE, "", "");
    }

    public Channel(String name, String group, String url, String type, String id, String logo) {
        this.name = name;
        this.group = group;
        this.url = url;
        this.type = type;
        this.id = id;
        this.logo = logo;
    }

    /** Identificador usado em favoritos. Séries não têm URL própria. */
    public String key() {
        return url.isEmpty() ? type + ":" + id : url;
    }

    @Override
    public String toString() {
        return name;
    }
}
