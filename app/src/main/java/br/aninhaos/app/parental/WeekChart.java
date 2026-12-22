package br.aninhaos.app.parental;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import br.aninhaos.app.core.Theme;

/**
 * Grafico de barras dos ultimos 7 dias (minutos de uso por dia) do resumo semanal.
 * Barra de hoje em laranja; valor em cima de cada barra; dia da semana e data embaixo.
 */
final class WeekChart extends View {
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG), txt = new Paint(Paint.ANTI_ALIAS_FLAG), base = new Paint();
    private final RectF r = new RectF();
    private final long[] secs;
    private final String[] days, dates;

    /** secs[0] = 6 dias atras ... secs[6] = hoje. */
    WeekChart(Context c, long[] secs, String[] days, String[] dates) {
        super(c);
        this.secs = secs;
        this.days = days;
        this.dates = dates;
        txt.setTextAlign(Paint.Align.CENTER);
        base.setColor(0x22000000);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), dp = getResources().getDisplayMetrics().density;
        float top = 24 * dp, bottom = h - 40 * dp, col = w / 7f, bw = Math.min(col * 0.56f, 56 * dp);
        long max = 30 * 60; // escala minima de 30 min (dias curtos nao viram barras enormes)
        for (long s : secs) max = Math.max(max, s);
        c.drawRect(0, bottom, w, bottom + Math.max(1, dp), base);
        for (int i = 0; i < 7; i++) {
            float cx = col * (i + 0.5f), bh = (bottom - top) * secs[i] / (float) max;
            bar.setColor(i == 6 ? Theme.ORANGE : 0xFF7EC3E8);
            if (secs[i] > 0) {
                r.set(cx - bw / 2f, bottom - Math.max(bh, 3 * dp), cx + bw / 2f, bottom);
                c.drawRoundRect(r, 6 * dp, 6 * dp, bar);
            }
            txt.setColor(Theme.TEXT);
            txt.setTextSize(13 * dp);
            txt.setTypeface(Theme.BOLD);
            long min = secs[i] / 60;
            String v = min < 1 ? (secs[i] > 0 ? "<1" : "–") : min < 60 ? min + "m" : (min / 60) + "h" + (min % 60 < 10 ? "0" : "") + (min % 60);
            c.drawText(v, cx, bottom - Math.max(bh, 3 * dp) - 6 * dp, txt);
            txt.setTypeface(Theme.REGULAR);
            txt.setColor(i == 6 ? Theme.ORANGE_DARK : Theme.TEXT_SOFT);
            txt.setTextSize(13 * dp);
            c.drawText(days[i], cx, bottom + 17 * dp, txt);
            txt.setTextSize(11 * dp);
            c.drawText(dates[i], cx, bottom + 32 * dp, txt);
        }
    }
}
