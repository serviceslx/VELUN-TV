package com.meuplayer.app;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lê listas M3U linha a linha. */
public final class M3uParser {
    private static final Pattern LOGO = Pattern.compile("tvg-logo=\"([^\"]*)\"");
    private static final Pattern GROUP = Pattern.compile("group-title=\"([^\"]*)\"");
    // O nome vem depois da primeira vírgula que está fora das aspas.
    private static final Pattern NAME = Pattern.compile("^#EXTINF:(?:[^\",]|\"[^\"]*\")*,(.*)$");

    public static List<Channel> parse(BufferedReader in) throws IOException {
        List<Channel> out = new ArrayList<>();
        String line, name = null, group = "Sem categoria", logo = "";
        while ((line = in.readLine()) != null) {
            line = line.replace("\uFEFF", "").trim();
            if (line.startsWith("#EXTINF")) {
                Matcher n = NAME.matcher(line);
                name = n.matches() ? n.group(1).trim() : "Canal";
                Matcher l = LOGO.matcher(line);
                logo = l.find() ? l.group(1) : "";
                Matcher g = GROUP.matcher(line);
                group = g.find() && !g.group(1).isEmpty() ? g.group(1) : "Sem categoria";
            } else if (line.startsWith("#EXTGRP:")) {
                group = line.substring(8).trim();
            } else if (!line.isEmpty() && !line.startsWith("#") && name != null) {
                out.add(new Channel(name, group, line, Channel.LIVE, "", logo));
                name = null;
                group = "Sem categoria";
            }
        }
        return out;
    }
}
