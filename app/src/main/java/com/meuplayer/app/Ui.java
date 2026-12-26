package com.meuplayer.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Identidade visual da VELUN TV. */
final class Ui {
    static final int BG = Color.parseColor("#08060F");
    static final int BG_GLOW = Color.parseColor("#1D0F38");
    static final int CARD = Color.parseColor("#171128");
    static final int LINE = Color.parseColor("#362a55");
    static final int VIOLET = Color.parseColor("#6D28D9");
    static final int MAGENTA = Color.parseColor("#C026D3");
    static final int LILAC = Color.parseColor("#D8B4FE");
    static final int TEXT = Color.parseColor("#F5F0FF");
    static final int MUTED = Color.parseColor("#A79BC4");

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Fundo escuro com dois focos de luz roxa. */
    static Drawable background(Context c) {
        GradientDrawable base = new GradientDrawable();
        base.setColor(BG);
        return new LayerDrawable(new Drawable[]{base, glow(c, 0x665B21B6, 0.05f, 0f),
                glow(c, 0x44A21CAF, 0.95f, 1f)});
    }

    private static GradientDrawable glow(Context c, int color, float x, float y) {
        GradientDrawable g = new GradientDrawable();
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setColors(new int[]{color, color & 0x00FFFFFF});
        g.setGradientCenter(x, y);
        g.setGradientRadius(c.getResources().getDisplayMetrics().widthPixels * 0.55f);
        return g;
    }

    static GradientDrawable box(Context c, int fill, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(c, radius));
        return d;
    }

    static GradientDrawable panel(Context c, int fill, int radius) {
        GradientDrawable d = box(c, fill, radius);
        d.setStroke(dp(c, 1), LINE);
        return d;
    }

    static GradientDrawable gradient(Context c, int radius, int from, int to) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{from, to});
        d.setCornerRadius(dp(c, radius));
        return d;
    }

    static GradientDrawable gradient(Context c, int radius) {
        return gradient(c, radius, VIOLET, MAGENTA);
    }

    private static StateListDrawable states(Drawable lit, Drawable idle) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, lit);
        s.addState(new int[]{android.R.attr.state_focused}, lit);
        s.addState(new int[]{android.R.attr.state_selected}, lit);
        s.addState(new int[]{}, idle);
        return s;
    }

    /** Fundo que acende em roxo quando selecionado ou tocado. */
    static StateListDrawable focusable(Context c, int normal, int radius) {
        GradientDrawable lit = gradient(c, radius);
        lit.setStroke(dp(c, 2), LILAC);
        return states(lit, panel(c, normal, radius));
    }

    /** Só a borda, para não cobrir imagens. */
    static StateListDrawable outline(Context c, int radius) {
        GradientDrawable lit = box(c, 0x22C026D3, radius);
        lit.setStroke(dp(c, 3), LILAC);
        return states(lit, box(c, 0x00000000, radius));
    }

    static TextView text(Context c, String s, int sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    static TextView title(Context c, String s, int sp) {
        TextView t = text(c, s, sp, TEXT);
        t.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        return t;
    }

    static TextView button(Context c, String s) {
        TextView t = text(c, s, 15, TEXT);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 18), dp(c, 11), dp(c, 18), dp(c, 11));
        t.setBackground(focusable(c, CARD, 14));
        t.setFocusable(true);
        t.setClickable(true);
        grow(t);
        return t;
    }

    /** Aumenta levemente o item em foco (bom para controle remoto). */
    static void grow(View v) {
        v.setOnFocusChangeListener((view, has) ->
                view.animate().scaleX(has ? 1.04f : 1f).scaleY(has ? 1.04f : 1f).setDuration(120));
    }

    static EditText field(Context c, String hint, boolean password) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextSize(15);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setInputType(InputType.TYPE_CLASS_TEXT | (password
                ? InputType.TYPE_TEXT_VARIATION_PASSWORD : InputType.TYPE_TEXT_VARIATION_URI));
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        e.setPadding(dp(c, 16), dp(c, 11), dp(c, 16), dp(c, 11));
        GradientDrawable lit = box(c, BG_GLOW, 14);
        lit.setStroke(dp(c, 2), MAGENTA);
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, lit);
        s.addState(new int[]{}, panel(c, 0xFF0F0B1C, 14));
        e.setBackground(s);
        return e;
    }

    /** Marca: VELUN em degradê com TV menor. */
    static LinearLayout brand(Context c, int sp) {
        LinearLayout row = new LinearLayout(c);
        row.setBaselineAligned(true);
        TextView velun = title(c, "VELUN", sp);
        velun.setLetterSpacing(0.12f);
        float w = velun.getPaint().measureText("VELUN") * 1.15f;
        velun.getPaint().setShader(new LinearGradient(0, 0, w, 0, LILAC, MAGENTA, Shader.TileMode.CLAMP));
        TextView tv = text(c, "  TV", Math.max(12, sp / 2), MUTED);
        tv.setLetterSpacing(0.3f);
        row.addView(velun);
        row.addView(tv);
        return row;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams lp(Context c, int w, int h, int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        int m = dp(c, margin);
        p.setMargins(m, m, m, m);
        return p;
    }
}
