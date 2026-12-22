package br.aninhaos.app.core;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;

/** Paleta e medidas da identidade visual Aninha OS (laranja + pastel do Documento Mestre). */
public final class Theme {
    private Theme() {}

    // Fundo e texto
    public static final int BG = 0xFFFFF6EC;          // creme
    public static final int TEXT = 0xFF41414A;
    public static final int TEXT_SOFT = 0xFF7A7A85;
    public static final int WHITE = 0xFFFFFFFF;

    // Cor principal (laranja) e tons de apoio
    public static final int ORANGE = 0xFFF7A35C;
    public static final int ORANGE_DARK = 0xFFE8833A;
    public static final int ORANGE_LIGHT = 0xFFFCD9B8;

    // Pastel do Documento Mestre
    public static final int BLUE = 0xFF9CCBEF;
    public static final int BLUE_DARK = 0xFF6FA9D8;
    public static final int LILAC = 0xFFC9B3EC;
    public static final int LILAC_DARK = 0xFFA88AD8;
    public static final int PINK = 0xFFF4C9D8;
    public static final int GREEN = 0xFFA9D9B6;
    public static final int GREEN_DARK = 0xFF7DBF90;
    public static final int YELLOW = 0xFFF8E6A8;
    public static final int RED_SOFT = 0xFFF08A7E;
    public static final int GREY = 0xFFD6D3CF;
    public static final int GREY_DARK = 0xFFB3AFA9;

    public static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);
    public static final Typeface REGULAR = Typeface.create("sans-serif", Typeface.NORMAL);

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }
}
