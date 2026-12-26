package com.meuplayer.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
    static final int CARD = Color.parseColor("#151022");
    static final int LINE = Color.parseColor("#2C2244");
    static final int VIOLET = Color.parseColor("#6D28D9");
    static final int MAGENTA = Color.parseColor("#C026D3");
    static final int LILAC = Color.parseColor("#D8B4FE");
    static final int TEXT = Color.parseColor("#F5F0FF");
    static final int MUTED = Color.parseColor("#9C90B8");

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable background() {
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{BG_GLOW, BG, BG});
    }

    static GradientDrawable box(Context c, int fill, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(c, radius));
        return d;
    }

    static GradientDrawable gradient(Context c, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{VIOLET, MAGENTA});
        d.setCornerRadius(dp(c, radius));
        return d;
    }

    /** Fundo que acende em roxo quando selecionado ou tocado. */
    static StateListDrawable focusable(Context c, int normal, int radius) {
        GradientDrawable idle = box(c, normal, radius);
        idle.setStroke(dp(c, 1), LINE);
        GradientDrawable lit = gradient(c, radius);
        lit.setStroke(dp(c, 2), LILAC);
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, lit);
        s.addState(new int[]{android.R.attr.state_focused}, lit);
        s.addState(new int[]{android.R.attr.state_selected}, lit);
        s.addState(new int[]{}, idle);
        return s;
    }

    static TextView text(Context c, String s, int sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    static TextView button(Context c, String s) {
        TextView t = text(c, s, 16, TEXT);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
        t.setBackground(focusable(c, CARD, 26));
        t.setFocusable(true);
        t.setClickable(true);
        grow(t);
        return t;
    }

    /** Aumenta levemente o item em foco (bom para controle remoto). */
    static void grow(View v) {
        v.setOnFocusChangeListener((view, has) ->
                view.animate().scaleX(has ? 1.05f : 1f).scaleY(has ? 1.05f : 1f).setDuration(120));
    }

    static EditText field(Context c, String hint, boolean password) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextSize(16);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setInputType(InputType.TYPE_CLASS_TEXT | (password
                ? InputType.TYPE_TEXT_VARIATION_PASSWORD : InputType.TYPE_TEXT_VARIATION_URI));
        e.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        e.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
        GradientDrawable idle = box(c, CARD, 14);
        idle.setStroke(dp(c, 1), LINE);
        GradientDrawable lit = box(c, BG_GLOW, 14);
        lit.setStroke(dp(c, 2), MAGENTA);
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, lit);
        s.addState(new int[]{}, idle);
        e.setBackground(s);
        return e;
    }

    /** Marca: VELUN em degradê com TV menor. */
    static LinearLayout brand(Context c, int sp) {
        LinearLayout row = new LinearLayout(c);
        row.setBaselineAligned(true);
        TextView velun = text(c, "VELUN", sp, TEXT);
        velun.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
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
