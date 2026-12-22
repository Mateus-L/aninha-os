package br.aninhaos.app.lock;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import br.aninhaos.app.R;
import br.aninhaos.app.core.AppLog;
import br.aninhaos.app.core.Voice;

/**
 * Tela de bloqueio Aninha OS (ADR-013).
 * - Desliga o "deslize para desbloquear" do Android (e o som dele) via KeyguardLock.
 *   So funciona quando o bloqueio do Android NAO tem senha/padrao: com bloqueio seguro, o Android
 *   ignora o pedido e a tela dele continua valendo (nao enfraquecemos autenticacao nenhuma).
 * - Ao apagar a tela, ja deixa a LockActivity pronta: quando a crianca ligar, ve o Aninha.
 * - Servico em primeiro plano (notificacao de prioridade minima, sem icone na barra) para o
 *   Android nao matar o processo: se ele morrer, o bloqueio padrao volta sozinho.
 * - Tempo de uso (B1): verifica o tempo restante com a tela ligada, toca os avisos de 10 e 5 min
 *   (balao + voz) e, no fim, mantem a tela "hora de descansar" na frente ate o PIN.
 * - Uso (resumo semanal): a cada ~15 s com a tela acesa, anota o que esta na frente (UsageSampler),
 *   numa thread de fundo para a gravacao nunca travar a tela.
 * - Limpeza (#7, v0.7.0): a cada 10 min fecha jogos instalados esquecidos em segundo plano (BackgroundCleaner).
 * - Recentes (v0.7.8): segurar o Home abre a lista de apps abertos do Android; com a tela acesa, a cada
 *   250 ms olha a tela da frente e, se for essa lista, volta para o jogo/tela de antes (RecentsRule).
 * A tela Aninha NAO e uma barreira de seguranca: e so a "porta de entrada" infantil.
 * O que protege as configuracoes continua sendo o PIN da area dos responsaveis.
 */
public class LockService extends Service {
    private static final int NOTIF_ID = 1306;
    private KeyguardManager.KeyguardLock keyguardLock;

    private static final long TICK_MAX_MS = 15_000L, TICK_BLOCKED_MS = 1_500L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() { checkTime(); }
    };

    private android.os.HandlerThread bgThread;
    private Handler bg;
    private final Runnable sampleTick = new Runnable() {
        @Override
        public void run() {
            UsageSampler.sample(LockService.this);
            bg.postDelayed(this, UsageSampler.PERIOD_MS);
        }
    };

    /** #7: fecha jogos esquecidos em segundo plano a cada 10 min (tela acesa ou apagada). */
    private final Runnable cleanTick = new Runnable() {
        @Override
        public void run() {
            BackgroundCleaner.run(LockService.this);
            bg.postDelayed(this, CleanerRule.PERIOD_MS);
        }
    };

    /** v0.7.8: fecha a lista de recentes (segurar o Home) e volta para onde a crianca estava. */
    private final Runnable recentsTick = new Runnable() {
        @Override
        public void run() {
            closeRecents();
            bg.postDelayed(this, RecentsRule.PERIOD_MS);
        }
    };

    @SuppressWarnings("deprecation")
    private void closeRecents() {
        try {
            android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
            java.util.List<android.app.ActivityManager.RunningTaskInfo> tasks = am.getRunningTasks(4);
            if (tasks == null || tasks.isEmpty() || tasks.get(0).topActivity == null) return;
            android.content.ComponentName top = tasks.get(0).topActivity;
            if (!RecentsRule.isRecents(top.getPackageName(), top.getClassName())) return;
            java.util.List<String> pk = new java.util.ArrayList<>(), cl = new java.util.ArrayList<>();
            for (android.app.ActivityManager.RunningTaskInfo t : tasks) {
                pk.add(t.topActivity == null ? null : t.topActivity.getPackageName());
                cl.add(t.topActivity == null ? null : t.topActivity.getClassName());
            }
            int i = RecentsRule.returnTo(pk, cl);
            if (i > 0) {
                am.moveTaskToFront(tasks.get(i).id, 0);
                AppLog.i("recentes: fechado, voltou para " + pk.get(i));
            } else {
                startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                        .setPackage(getPackageName()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                AppLog.i("recentes: fechado, voltou para a tela inicial");
            }
        } catch (RuntimeException e) {
            AppLog.w("recentes", e);
        }
    }

    private void usageOn() {
        if (bg == null) return;
        bg.removeCallbacks(recentsTick);
        bg.postDelayed(recentsTick, RecentsRule.PERIOD_MS);
        bg.removeCallbacks(sampleTick);
        bg.post(new Runnable() {
            @Override
            public void run() { UsageSampler.start(); }
        });
        bg.postDelayed(sampleTick, UsageSampler.PERIOD_MS);
    }

    private void usageOff() {
        if (bg == null) return;
        bg.removeCallbacks(sampleTick);
        bg.removeCallbacks(recentsTick); // tela apagada: nao ha lista de recentes para fechar
        bg.post(new Runnable() {
            @Override
            public void run() { UsageSampler.stop(LockService.this); }
        });
    }

    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(a)) {
                handler.removeCallbacks(tick); // tela apagada: o prazo absoluto continua valendo sozinho
                usageOff();
                LockActivity.show(c);
            } else if (Intent.ACTION_SCREEN_ON.equals(a) || Intent.ACTION_TIME_CHANGED.equals(a)
                    || Intent.ACTION_TIMEZONE_CHANGED.equals(a)) {
                if (Intent.ACTION_SCREEN_ON.equals(a)) usageOn();
                checkTime();
            }
        }
    };

    /** Pede uma verificacao imediata (ex.: responsavel mudou o limite). */
    public static void recheck(Context c) {
        try {
            c.startService(new Intent(c, LockService.class).setAction(ACTION_RECHECK));
        } catch (RuntimeException e) {
            AppLog.w("recheck tempo", e);
        }
    }

    private static final String ACTION_RECHECK = "br.aninhaos.app.action.RECHECK_TIME";

    @SuppressWarnings("deprecation") // isScreenOn: isInteractive so na API 20
    private boolean screenOn() {
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        return pm == null || pm.isScreenOn();
    }

    private void checkTime() {
        handler.removeCallbacks(tick);
        if (!screenOn()) return; // reavalia no SCREEN_ON
        // Hora de dormir vem antes de tudo: no horario, a tela de dormir fica na frente (menos na area dos pais)
        boolean bed = false;
        try {
            bed = Bedtime.isNow(this);
        } catch (RuntimeException e) {
            AppLog.w("verificar hora de dormir", e);
        }
        if (bed) {
            if (!BedtimeActivity.resumed && !Guard.adminOnTop()) BedtimeActivity.show(this);
            handler.postDelayed(tick, TICK_BLOCKED_MS);
            return;
        }
        long next = Long.MAX_VALUE;
        ScreenTime.Check r;
        try {
            r = ScreenTime.check(this);
        } catch (RuntimeException e) {
            AppLog.w("verificar tempo de uso", e);
            handler.postDelayed(tick, TICK_MAX_MS);
            return;
        }
        switch (r.warning) {
            case TEN:
                TimeWarning.show(this, 10);
                Voice.get(this).say("voz_10min");
                break;
            case FIVE:
                TimeWarning.show(this, 5);
                Voice.get(this).say("voz_5min");
                break;
            case END:
                Voice.get(this).say("voz_descansar");
                break;
            default:
                break;
        }
        if (r.blocked()) {
            if (!TimeUpActivity.resumed && !Guard.adminOnTop()) TimeUpActivity.show(this);
            next = TICK_BLOCKED_MS;
        } else if (r.remaining != Long.MAX_VALUE) {
            next = nextDelay(r.remaining);
        }
        // acorda tambem na hora de comecar a hora de dormir (sem limite de tempo, so isso agenda)
        long bedIn = Bedtime.msUntilStart(this);
        if (bedIn != Long.MAX_VALUE) next = Math.min(next, Math.max(1_000L, bedIn + 500));
        if (next != Long.MAX_VALUE) handler.postDelayed(tick, next);
    }

    /** Acorda logo depois do proximo marco (10 min, 5 min, fim), no maximo a cada 15 s. */
    static long nextDelay(long remaining) {
        long next = remaining > SessionClock.WARN_10 ? SessionClock.WARN_10
                : remaining > SessionClock.WARN_5 ? SessionClock.WARN_5 : 0;
        return Math.max(1_000L, Math.min(TICK_MAX_MS, remaining - next + 300));
    }

    public static void start(Context c) {
        try {
            c.startService(new Intent(c, LockService.class));
        } catch (RuntimeException e) {
            AppLog.w("iniciar LockService", e);
        }
    }

    @Override
    @SuppressWarnings("deprecation") // KeyguardLock: unico caminho na API 17 para um launcher comum
    public void onCreate() {
        br.aninhaos.app.core.Prefs.loadLang(this); // avisos de tempo falam no idioma escolhido
        super.onCreate();
        KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        if (km != null && !km.isKeyguardSecure()) {
            keyguardLock = km.newKeyguardLock("aninha-os");
            keyguardLock.disableKeyguard();
        } else {
            AppLog.i("bloqueio do Android com senha: mantido; tela Aninha aparece depois dele");
        }
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(screenOff, f);
        startForeground(NOTIF_ID, notification());
        bgThread = new android.os.HandlerThread("aninha-uso", android.os.Process.THREAD_PRIORITY_BACKGROUND);
        bgThread.start();
        bg = new Handler(bgThread.getLooper());
        BackgroundCleaner.serviceStarted();
        bg.postDelayed(cleanTick, CleanerRule.PERIOD_MS);
        if (screenOn()) usageOn();
        checkTime();
    }

    @SuppressWarnings("deprecation")
    private Notification notification() {
        return new Notification.Builder(this)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle("Aninha OS")
                .setContentText(br.aninhaos.app.core.L.t("Aninha OS ativo", "Aninha OS active"))
                .setPriority(Notification.PRIORITY_MIN)
                .setOngoing(true)
                .build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_RECHECK.equals(intent.getAction())) checkTime();
        return START_STICKY; // morto por falta de memoria: o Android recria
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onDestroy() {
        handler.removeCallbacks(tick);
        if (bg != null) { bg.removeCallbacks(sampleTick); bg.removeCallbacks(cleanTick); bg.removeCallbacks(recentsTick); }
        if (bgThread != null) bgThread.quit(); // quitSafely so na API 18
        try { unregisterReceiver(screenOff); } catch (RuntimeException ignored) { }
        if (keyguardLock != null) keyguardLock.reenableKeyguard();
        keyguardLock = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
