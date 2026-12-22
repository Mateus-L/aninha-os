package br.aninhaos.app.lock;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.os.SystemClock;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Db;
import br.aninhaos.app.core.UsageStats;

/**
 * Amostra "o que esta na frente" a cada ~15 s com a tela acesa (chamado pelo LockService numa thread
 * de fundo, para a gravacao no banco nunca travar a tela) e soma o tempo na tela/jogo certo.
 * Conta: telas do Aninha (menos bloqueio, PIN, area dos pais e descanso) e jogos liberados na biblioteca.
 * Ignora o resto (configuracoes do Android etc.). So duracao: nada de conteudo.
 */
final class UsageSampler {
    static final long PERIOD_MS = 15_000L, MAX_GAP_MS = 20_000L;
    private static long last, lastPruneDay = -1;

    private UsageSampler() { }

    /** Tela acendeu (ou o servico comecou): a contagem comeca agora. */
    static synchronized void start() { last = SystemClock.elapsedRealtime(); }

    /** Tela apagou: fecha o periodo atual e para. */
    static synchronized void stop(Context c) {
        sample(c);
        last = 0;
    }

    @SuppressWarnings("deprecation") // getRunningTasks: o unico jeito na API 17 (permissao GET_TASKS)
    static synchronized void sample(Context c) {
        long now = SystemClock.elapsedRealtime();
        if (last == 0) { last = now; return; }
        long gap = Math.min(MAX_GAP_MS, now - last);
        last = now;
        if (gap < 1000) return;
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            List<ActivityManager.RunningTaskInfo> tasks = am == null ? null : am.getRunningTasks(1);
            if (tasks == null || tasks.isEmpty() || tasks.get(0).topActivity == null) return;
            ComponentName top = tasks.get(0).topActivity;
            BackgroundCleaner.sawForeground(top.getPackageName()); // #7: "ultimo uso" para a limpeza
            String key;
            Db db = Db.get(c);
            if (top.getPackageName().equals(c.getPackageName())) {
                String cls = top.getClassName();
                cls = cls.substring(cls.lastIndexOf('.') + 1);
                if (UsageStats.ignored(cls)) return;
                key = UsageStats.keyFor(cls);
            } else if (db.allowedPackages().contains(top.getPackageName())) {
                key = "app:" + top.getPackageName();
            } else {
                return;
            }
            long wall = System.currentTimeMillis();
            long day = UsageStats.localDay(wall, TimeZone.getDefault().getOffset(wall));
            Calendar cal = Calendar.getInstance();
            db.addUsage(day, cal.get(Calendar.HOUR_OF_DAY), key, gap / 1000);
            if (day != lastPruneDay) { // uma vez por dia: apaga o que passou de 8 semanas
                lastPruneDay = day;
                db.pruneUsage(day - UsageStats.KEEP_DAYS);
            }
        } catch (RuntimeException e) {
            AppLog.w("amostra de uso", e);
        }
    }
}
