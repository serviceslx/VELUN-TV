package com.meuplayer.app;

import android.content.Context;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;

/** Criação do player, usada na prévia e na tela cheia. */
final class Players {

    static ExoPlayer create(Context c) {
        DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
                .setUserAgent("VelunTV/1.1")
                .setAllowCrossProtocolRedirects(true);
        return new ExoPlayer.Builder(c)
                .setMediaSourceFactory(new DefaultMediaSourceFactory(new DefaultDataSource.Factory(c, http)))
                .build();
    }

    /** Na segunda tentativa troca o formato (TS e HLS). */
    static MediaItem item(Channel c, boolean preferHls, boolean second) {
        String url = c.url;
        MediaItem.Builder item = new MediaItem.Builder();
        if (c.type.equals(Channel.LIVE) && url.endsWith(".ts") && !c.id.isEmpty()) {
            if (preferHls != second) url = url.substring(0, url.length() - 3) + ".m3u8";
            if (url.endsWith(".m3u8")) item.setMimeType(MimeTypes.APPLICATION_M3U8);
        } else if (second || url.contains("m3u8")) {
            item.setMimeType(MimeTypes.APPLICATION_M3U8);
        }
        return item.setUri(url).build();
    }
}
