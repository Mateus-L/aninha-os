package br.aninhaos.app.lock;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.SystemClock;
import android.provider.Settings;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.aninhaos.app.core.AppLog;

/**
 * #7 (v0.7.0): a cada 10 min (LockService, thread de fundo; tambem com a tela apagada) fecha os jogos instalados
 * esquecidos em segundo plano (ex.: Hair Salon 3 segurando ~190 MB). Usa ActivityManager.killBackgroundProcesses
 * (permissao normal KILL_BACKGROUND_PROCESSES, sem root): o Android so mata processo que ja esta em segundo plano,
 * igual ao que ele faria sozinho com pouca memoria. Regra em {@link CleanerRule}. Tudo vai para o log (tag AninhaOS).
 */
public final class BackgroundCleaner {
    private static final Map<String, Long> lastForeground = new HashMap<>();
    private static long serviceStart;

    private BackgroundCleaner() { }

    static synchronized void serviceStarted() { serviceStart = SystemClock.elapsedRealtime(); }

    /** Chamado pelo UsageSampler a cada amostra (15 s com a tela acesa) com o pacote da frente. */
    static synchronized void sawForeground(String pkg) {
        if (pkg != null) lastForeground.put(pkg, SystemClock.elapsedRealtime());
    }

    static synchronized int run(Context c) { return run(c, false); }

    /** @param force QA pelo adb: ignora o "usado ha pouco" (as outras protecoes continuam valendo). */
    @SuppressWarnings("deprecation")
    public static synchronized int run(Context c, boolean force) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) return 0;
        long now = SystemClock.elapsedRealtime();
        int closed = 0;
        try {
            String own = c.getPackageName(), front = null;
            List<ActivityManager.RunningTaskInfo> tasks = am.getRunningTasks(1);
            if (tasks != null && !tasks.isEmpty() && tasks.get(0).topActivity != null) {
                front = tasks.get(0).topActivity.getPackageName();
                sawForeground(front);
            }
            String ime = CleanerRule.imePackage(Settings.Secure.getString(c.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD));
            List<ActivityManager.RunningAppProcessInfo> procs = am.getRunningAppProcesses();
            if (procs == null) return 0;
            // um pacote pode ter varios processos: vale a MAIOR prioridade (menor importance) entre eles
            Map<String, Integer> best = new HashMap<>();
            for (ActivityManager.RunningAppProcessInfo pi : procs) {
                if (pi.pkgList == null) continue;
                for (String pkg : pi.pkgList) {
                    Integer cur = best.get(pkg);
                    if (cur == null || pi.importance < cur) best.put(pkg, pi.importance);
                }
            }
            PackageManager pm = c.getPackageManager();
            Set<String> kill = new LinkedHashSet<>();
            for (Map.Entry<String, Integer> e : best.entrySet()) {
                String pkg = e.getKey();
                boolean user;
                try {
                    int f = pm.getApplicationInfo(pkg, 0).flags;
                    user = (f & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) == 0;
                } catch (PackageManager.NameNotFoundException ex) {
                    continue;
                }
                Long lf = lastForeground.get(pkg);
                if (CleanerRule.keepReason(pkg, own, front, ime, user, e.getValue(), force ? 0 : lf == null ? 0 : lf, force ? 0 : serviceStart, now) == null) {
                    kill.add(pkg);
                }
            }
            if (kill.isEmpty()) return 0;
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            long before = mi.availMem;
            for (String pkg : kill) {
                am.killBackgroundProcesses(pkg);
                Long lf = lastForeground.get(pkg);
                long idleMin = (now - Math.max(lf == null ? 0 : lf, serviceStart)) / 60_000L;
                AppLog.i("limpeza: fechado em segundo plano " + pkg + " (sem uso ha " + idleMin + " min)");
                closed++;
            }
            am.getMemoryInfo(mi);
            AppLog.i("limpeza: " + closed + " app(s); RAM livre " + before / 1048576 + " -> " + mi.availMem / 1048576 + " MB");
        } catch (RuntimeException e) {
            AppLog.w("limpeza de segundo plano", e);
        }
        return closed;
    }
}
