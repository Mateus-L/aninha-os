package br.aninhaos.app.core;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Estrutura comum das telas infantis: fundo + barra com "casinha" (voltar) + relogio/bateria. */
public final class Screens {
    private Screens() {}

    /** Partes da tela montada por {@link #kidFrame}. */
    public static final class Frame {
        public FrameLayout root;
        public FrameLayout topBar;
        public FrameLayout content;
        public Widgets.RoundButton home;
    }

    /**
     * Monta: fundo creme, barra superior (botao casinha a esquerda, relogio/bateria a direita)
     * e uma area de conteudo. O botao casinha fecha a tela (volta para a Home).
     */
    public static Frame kidFrame(final Activity a, int homeColor, int homeDark) {
        Frame f = new Frame();
        f.root = new FrameLayout(a);
        f.root.addView(new Widgets.Sky(a), match());

        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        f.root.addView(col, match());

        f.topBar = new FrameLayout(a);
        col.addView(f.topBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(a, 64)));

        f.home = new Widgets.RoundButton(a, homeColor, homeDark, Icons.Kind.HOME);
        int hs = Theme.dp(a, 54);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(hs, hs, Gravity.START | Gravity.CENTER_VERTICAL);
        hp.leftMargin = Theme.dp(a, 14);
        f.topBar.addView(f.home, hp);
        f.home.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { a.finish(); }
        });

        Widgets.Status st = new Widgets.Status(a);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(Theme.dp(a, 200), Theme.dp(a, 30), Gravity.END | Gravity.CENTER_VERTICAL);
        sp.rightMargin = Theme.dp(a, 16);
        f.topBar.addView(st, sp);

        f.content = new FrameLayout(a);
        col.addView(f.content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return f;
    }

    public static FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    public static TextView message(Activity a, String text, int sizeSp) {
        TextView t = new TextView(a);
        t.setText(text);
        t.setTextColor(Theme.TEXT);
        t.setTypeface(Theme.BOLD);
        t.setTextSize(sizeSp);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    /** Estado vazio amigavel: icone grande + frase curta (para o adulto). */
    public static View emptyState(Activity a, final Icons.Kind icon, final int color, String text) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        View art = new View(a) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override
            protected void onDraw(Canvas c) {
                p.setColor(color);
                float r = Math.min(getWidth(), getHeight()) / 2f;
                c.drawCircle(getWidth() / 2f, getHeight() / 2f, r, p);
                Icons.draw(c, icon, getWidth() / 2f, getHeight() / 2f, r * 1.2f, Theme.WHITE, color);
            }
        };
        int s = Theme.dp(a, 140);
        l.addView(art, new LinearLayout.LayoutParams(s, s));
        TextView t = message(a, text, 22);
        t.setPadding(Theme.dp(a, 24), Theme.dp(a, 18), Theme.dp(a, 24), 0);
        l.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return l;
    }
}
