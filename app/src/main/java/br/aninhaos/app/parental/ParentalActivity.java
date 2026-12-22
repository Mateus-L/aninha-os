package br.aninhaos.app.parental;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.io.File;
import java.util.List;

import br.aninhaos.app.core.Db;
import br.aninhaos.app.core.Family;
import br.aninhaos.app.core.L;
import br.aninhaos.app.core.Prefs;
import br.aninhaos.app.core.Theme;
import br.aninhaos.app.media.MediaActivity;
import br.aninhaos.app.media.MediaScanner;
import br.aninhaos.app.media.MediaStorage;

/**
 * Area dos responsaveis. So ha botoes que funcionam de verdade (regra do mestre).
 * Reiniciar/desligar NAO aparecem: o app nao tem permissao de sistema para isso (botao fisico).
 * Sessao: expira apos 2 min sem toque, ao apagar a tela ou ao sair para fora do app.
 */
public class ParentalActivity extends Activity {
    private static final long IDLE_MS = 2 * 60_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean internalNav;
    private TextView wifiState;
    private Button wifiBtn;

    private final Runnable expire = new Runnable() {
        @Override
        public void run() {
            Db.get(ParentalActivity.this).audit("ADMIN_TIMEOUT", null);
            finish();
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        Prefs.loadLang(this);
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_SECURE);
        Db.get(this).audit("ADMIN_OPEN", null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        br.aninhaos.app.lock.Guard.adminResumed();
        internalNav = false;
        build();
        onUserInteraction();
    }

    @Override
    public void onUserInteraction() {
        handler.removeCallbacks(expire);
        handler.postDelayed(expire, IDLE_MS);
    }

    @Override
    protected void onPause() {
        br.aninhaos.app.lock.Guard.adminPaused();
        super.onPause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        handler.removeCallbacks(expire);
        if (!internalNav) finish(); // saiu do app ou apagou a tela: exige PIN de novo
    }

    private void openInternal(Intent i) {
        internalNav = true;
        startActivity(i);
    }

    // ---------------- UI ----------------

    private LinearLayout list;

    private void build() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Theme.BG);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int p = Theme.dp(this, 24);
        list.setPadding(p, p, p, p);
        sv.addView(list);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = label(Family.get(this).parentArea(L.en()), 28, Theme.TEXT);
        header.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(button(L.t("Voltar para o Aninha OS", "Back to Aninha OS"), Theme.ORANGE, new View.OnClickListener() {
            @Override
            public void onClick(View v) { finish(); }
        }));
        list.addView(header);

        language();
        weekSummary();

        // Jogos
        section(L.t("Jogos", "Games"));
        int n = Db.get(this).allowedPackages().size();
        list.addView(label(n + L.t(" de ", " of ") + Db.MAX_GAMES + L.t(" jogos na biblioteca.", " games in the library."), 18, Theme.TEXT_SOFT));
        list.addView(button(L.t("Escolher jogos", "Choose games"), Theme.ORANGE, new View.OnClickListener() {
            @Override
            public void onClick(View v) { openInternal(new Intent(ParentalActivity.this, AppPickerActivity.class)); }
        }));

        // Tempo de uso (B1)
        section(L.t("Tempo de uso", "Screen time"));
        final int cur = br.aninhaos.app.lock.ScreenTime.limitMinutes(this);
        long rem = br.aninhaos.app.lock.ScreenTime.remaining(this);
        list.addView(label(cur == 0 ? L.t("Sem limite. Escolha um tempo para ativar.", "No limit. Pick a time to turn it on.")
                : L.t("Limite: ", "Limit: ") + cur + L.t(" min por sessão. Restam ", " min per session. Left: ") + br.aninhaos.app.lock.SessionClock.human(rem) + ".", 18, Theme.TEXT_SOFT));
        LinearLayout trow = new LinearLayout(this);
        for (final int m : br.aninhaos.app.lock.ScreenTime.OPTIONS_MIN) {
            Button tb = button(m == 0 ? L.t("Sem limite", "No limit") : m + " min", m == cur ? Theme.ORANGE_DARK : Theme.GREY_DARK, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    br.aninhaos.app.lock.ScreenTime.setLimitMinutes(ParentalActivity.this, m);
                    br.aninhaos.app.lock.LockService.recheck(ParentalActivity.this);
                    build();
                }
            });
            tb.setTextSize(15);
            int ph = Theme.dp(this, 12);
            tb.setPadding(ph, 0, ph, 0);
            ((LinearLayout.LayoutParams) tb.getLayoutParams()).rightMargin = Theme.dp(this, 6);
            trow.addView(tb);
        }
        android.widget.HorizontalScrollView tsv = new android.widget.HorizontalScrollView(this);
        tsv.addView(trow);
        list.addView(tsv);
        list.addView(label(L.t("Escolher um tempo (ou tocar no mesmo de novo) recomeça a contagem agora. O tempo corre mesmo com a tela apagada ou o tablet desligado. Avisos com balão e voz aos 10 e aos 5 minutos; no fim, tudo bloqueia até o PIN, que libera uma nova sessão.", "Picking a time (or tapping the same one again) restarts the count now. Time keeps running with the screen off or the tablet turned off. Bubble and voice warnings at 10 and 5 minutes; at the end everything locks until the PIN starts a new session."), 15, Theme.TEXT_SOFT));

        // Hora de dormir
        section(L.t("Hora de dormir", "Bedtime"));
        final br.aninhaos.app.lock.BedtimeRule bed = br.aninhaos.app.lock.Bedtime.rule(this);
        boolean released = br.aninhaos.app.lock.Bedtime.releasedNow(this);
        list.addView(label(!bed.enabled() ? L.t("Desligada. Escolha um horário para ativar.", "Off. Pick a time to turn it on.")
                : L.t("Das ", "From ") + br.aninhaos.app.lock.BedtimeRule.hhmm(bed.startMin) + L.t(" às ", " to ") + br.aninhaos.app.lock.BedtimeRule.hhmm(bed.endMin)
                + (released ? L.t(" (liberada hoje)", " (released for today)") : "") + L.t(". Nesse horário o tablet só mostra a gatinha dormindo, com música de ninar baixando até silenciar e brilho reduzido.", ". During that time the tablet only shows the sleeping kitty, with a lullaby fading to silence and dimmed brightness."), 18, Theme.TEXT_SOFT));
        LinearLayout brow = new LinearLayout(this);
        for (final int m : br.aninhaos.app.lock.Bedtime.START_OPTIONS) {
            Button b = button(m < 0 ? L.t("Desligada", "Off") : br.aninhaos.app.lock.BedtimeRule.hhmm(m), m == bed.startMin ? Theme.ORANGE_DARK : Theme.GREY_DARK, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    br.aninhaos.app.lock.Bedtime.setStart(ParentalActivity.this, m);
                    Db.get(ParentalActivity.this).audit("DORMIR_INICIO", m < 0 ? "desligada" : br.aninhaos.app.lock.BedtimeRule.hhmm(m));
                    br.aninhaos.app.lock.LockService.recheck(ParentalActivity.this);
                    build();
                }
            });
            b.setTextSize(15);
            int ph = Theme.dp(this, 12);
            b.setPadding(ph, 0, ph, 0);
            ((LinearLayout.LayoutParams) b.getLayoutParams()).rightMargin = Theme.dp(this, 6);
            brow.addView(b);
        }
        android.widget.HorizontalScrollView bsv = new android.widget.HorizontalScrollView(this);
        bsv.addView(brow);
        list.addView(bsv);
        if (bed.enabled()) {
            LinearLayout erow = new LinearLayout(this);
            erow.setGravity(Gravity.CENTER_VERTICAL);
            erow.addView(label(L.t("Acorda às ", "Wakes up at "), 18, Theme.TEXT_SOFT));
            for (final int m : br.aninhaos.app.lock.Bedtime.END_OPTIONS) {
                Button b = button(br.aninhaos.app.lock.BedtimeRule.hhmm(m), m == bed.endMin ? Theme.ORANGE_DARK : Theme.GREY_DARK, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        br.aninhaos.app.lock.Bedtime.setEnd(ParentalActivity.this, m);
                        br.aninhaos.app.lock.LockService.recheck(ParentalActivity.this);
                        build();
                    }
                });
                b.setTextSize(15);
                int ph = Theme.dp(this, 12);
                b.setPadding(ph, 0, ph, 0);
                ((LinearLayout.LayoutParams) b.getLayoutParams()).rightMargin = Theme.dp(this, 6);
                erow.addView(b);
            }
            list.addView(erow);
            final boolean rel = released;
            list.addView(button(rel ? L.t("Voltar a valer hoje", "Turn back on for today") : L.t("Liberar só hoje", "Release just for today"), rel ? Theme.ORANGE_DARK : Theme.GREY_DARK, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    br.aninhaos.app.lock.Bedtime.releaseTonight(ParentalActivity.this, !rel);
                    Db.get(ParentalActivity.this).audit("DORMIR_LIBERAR", rel ? "voltou a valer" : "liberada hoje");
                    br.aninhaos.app.lock.LockService.recheck(ParentalActivity.this);
                    build();
                }
            }));
        }
        list.addView(label(L.t("Fora do horário, a Hora de dormir também fica na tela inicial para quando a criança quiser.", "Outside that time, Bedtime is also on the home screen whenever the child wants it."), 15, Theme.TEXT_SOFT));

        // Wi-Fi
        section("Wi-Fi");
        wifiState = label("", 18, Theme.TEXT_SOFT);
        list.addView(wifiState);
        LinearLayout wrow = new LinearLayout(this);
        wifiBtn = button("", Theme.BLUE_DARK, new View.OnClickListener() {
            @Override
            public void onClick(View v) { toggleWifi(); }
        });
        wrow.addView(wifiBtn);
        wrow.addView(button(L.t("Redes Wi-Fi do Android", "Android Wi-Fi networks"), Theme.GREY_DARK, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Db.get(ParentalActivity.this).audit("OPEN_WIFI_SETTINGS", null);
                startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));
            }
        }));
        list.addView(wrow);
        refreshWifi();

        // Volume
        section(L.t("Volume máximo", "Maximum volume"));
        final TextView vol = label("", 18, Theme.TEXT_SOFT);
        list.addView(vol);
        SeekBar sb = new SeekBar(this);
        sb.setMax(90);
        sb.setProgress(Prefs.volumeCapPct(this) - 10);
        vol.setText(L.t("Teto atual: ", "Current cap: ") + Prefs.volumeCapPct(this) + L.t("% do volume do tablet", "% of the tablet volume"));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int prog, boolean u) { vol.setText(L.t("Teto atual: ", "Current cap: ") + (prog + 10) + L.t("% do volume do tablet", "% of the tablet volume")); }

            @Override
            public void onStartTrackingTouch(SeekBar s) { }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                Prefs.setVolumeCapPct(ParentalActivity.this, s.getProgress() + 10);
                Prefs.enforceVolumeCap(ParentalActivity.this);
                Db.get(ParentalActivity.this).audit("VOLUME_CAP", (s.getProgress() + 10) + "%");
            }
        });
        list.addView(sb, new LinearLayout.LayoutParams(Theme.dp(this, 480), Theme.dp(this, 48)));
        list.addView(label(L.t("Vale dentro do Aninha OS (vídeos e telas). Dentro dos jogos instalados, o Android não permite limitar.", "Applies inside Aninha OS (videos and screens). Android does not allow limiting it inside installed games."), 15, Theme.TEXT_SOFT));

        // Brilho
        section(L.t("Brilho da tela", "Screen brightness"));
        final TextView bri = label("", 18, Theme.TEXT_SOFT);
        list.addView(bri);
        SeekBar bs = new SeekBar(this);
        bs.setMax(Brightness.MAX_PCT - Brightness.MIN_PCT);
        int briNow = Brightness.currentPct(this);
        bs.setProgress(briNow - Brightness.MIN_PCT);
        bri.setText(L.t("Brilho atual: ", "Current brightness: ") + briNow + "%");
        bs.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int prog, boolean fromUser) {
                int pct = prog + Brightness.MIN_PCT;
                bri.setText(L.t("Brilho atual: ", "Current brightness: ") + pct + "%");
                if (fromUser) Brightness.preview(ParentalActivity.this, pct); // muda na hora, enquanto arrasta
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) { }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                int pct = s.getProgress() + Brightness.MIN_PCT;
                boolean ok = Brightness.apply(ParentalActivity.this, pct);
                if (!ok) bri.setText(L.t("Não consegui mudar o brilho do tablet (permissão)", "Could not change the tablet brightness (permission)"));
                Db.get(ParentalActivity.this).audit("BRILHO", pct + "%");
            }
        });
        list.addView(bs, new LinearLayout.LayoutParams(Theme.dp(this, 480), Theme.dp(this, 48)));
        list.addView(label(L.t("Vale para o tablet todo, inclusive dentro dos jogos. O mínimo é ", "Applies to the whole tablet, games included. The minimum is ") + Brightness.MIN_PCT + L.t("% para a tela nunca ficar preta.", "% so the screen never goes black."), 15, Theme.TEXT_SOFT));

        // Musica e sons
        section(L.t("Música e sons", "Music and sounds"));
        LinearLayout mrow = new LinearLayout(this);
        final boolean mOn = Prefs.musicOn(this), sOn = Prefs.soundsOn(this);
        mrow.addView(button(mOn ? L.t("Música de fundo: LIGADA", "Background music: ON") : L.t("Música de fundo: desligada", "Background music: off"), mOn ? Theme.GREEN_DARK : Theme.GREY_DARK, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setMusicOn(ParentalActivity.this, !mOn);
                if (mOn) br.aninhaos.app.core.Sound.get(ParentalActivity.this).stopMusic();
                Db.get(ParentalActivity.this).audit("MUSIC", !mOn ? "on" : "off");
                build();
            }
        }));
        mrow.addView(button(sOn ? L.t("Sons dos toques: LIGADOS", "Touch sounds: ON") : L.t("Sons dos toques: desligados", "Touch sounds: off"), sOn ? Theme.GREEN_DARK : Theme.GREY_DARK, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setSoundsOn(ParentalActivity.this, !sOn);
                build();
            }
        }));
        list.addView(mrow);
        final boolean vOn = Prefs.voiceOn(this);
        list.addView(button(vOn ? L.t("Vozes: LIGADAS", "Voices: ON") : L.t("Vozes: desligadas", "Voices: off"), vOn ? Theme.GREEN_DARK : Theme.GREY_DARK, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setVoiceOn(ParentalActivity.this, !vOn);
                Db.get(ParentalActivity.this).audit("VOZ", !vOn ? "on" : "off");
                if (!vOn) br.aninhaos.app.core.Voice.get(ParentalActivity.this).say("voz_10min"); // amostra
                build();
            }
        }));

        // Fotos e filmes
        section(L.t("Fotos e filmes", "Photos and videos"));
        File aninha = MediaStorage.findAninhaFolder();
        String where;
        if (aninha == null) {
            where = L.t("Pasta \"Aninha\" não encontrada. Crie no cartão SD uma pasta \"Aninha\" com subpastas (ex.: Filmes, Desenhos, Fotos).", "Folder \"Aninha\" not found. On the SD card, create a folder \"Aninha\" with subfolders (e.g. Movies, Cartoons, Photos).");
        } else {
            MediaScanner.Result r = MediaScanner.scan(aninha);
            where = (MediaStorage.isOnSdCard(aninha) ? L.t("Cartão SD: ", "SD card: ") : L.t("Memória interna: ", "Internal storage: ")) + aninha.getAbsolutePath()
                    + "\n" + r.total + L.t(" arquivo(s) em ", " file(s) in ") + r.categories.size() + L.t(" categoria(s)", " category(ies)")
                    + (r.truncated ? L.t(" (limite de ", " (limit of ") + MediaScanner.MAX_ITEMS + L.t(" itens atingido)", " items reached)") : "") + ".";
        }
        list.addView(label(where, 16, Theme.TEXT_SOFT));
        File photos = MediaStorage.photosDir(this);
        int count = MediaScanner.cameraPhotos(photos).size();
        list.addView(label(count + L.t(" foto(s) tiradas pela câmera do app. Atenção: desinstalar o Aninha OS apaga essas fotos. Para copiar ao computador: adb pull ", " photo(s) taken with the app camera. Note: uninstalling Aninha OS deletes them. To copy them to a computer: adb pull ") + photos.getAbsolutePath(), 16, Theme.TEXT_SOFT));
        list.addView(button(L.t("Ver e apagar fotos da câmera", "View and delete camera photos"), Theme.LILAC_DARK, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(ParentalActivity.this, MediaActivity.class);
                i.putExtra(MediaActivity.EXTRA_ADMIN, true);
                openInternal(i);
            }
        }));

        // Aparelho
        section(L.t("Este tablet", "This tablet"));
        list.addView(label(deviceInfo(photos, aninha), 16, Theme.TEXT_SOFT));

        // Seguranca
        section(L.t("Segurança", "Security"));
        LinearLayout srow = new LinearLayout(this);
        srow.addView(button(L.t("Trocar PIN", "Change PIN"), Theme.ORANGE, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(ParentalActivity.this, PinActivity.class);
                i.putExtra(PinActivity.EXTRA_MODE, PinActivity.MODE_CHANGE);
                openInternal(i);
            }
        }));
        srow.addView(button(L.t("Configurações do Android", "Android settings"), Theme.GREY_DARK, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Db.get(ParentalActivity.this).audit("OPEN_ANDROID_SETTINGS", null);
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        }));
        list.addView(srow);
        list.addView(label(L.t("Esqueceu o PIN? Com o tablet no computador autorizado: adb shell content delete --uri content://br.aninhaos.app.admin/pin apaga SÓ o PIN (fotos e jogos ficam); o próximo acesso pede um PIN novo. Não use \"pm clear\": ele apaga também as fotos.", "Forgot the PIN? With the tablet on an authorized computer: adb shell content delete --uri content://br.aninhaos.app.admin/pin deletes ONLY the PIN (photos and games stay); the next access asks for a new PIN. Do not use \"pm clear\": it also deletes the photos."), 15, Theme.TEXT_SOFT));

        // Registro
        section(L.t("Registro de atividades (últimos 30)", "Activity log (last 30)"));
        StringBuilder sb2 = new StringBuilder();
        List<String[]> log = Db.get(this).recentAudit(30);
        for (String[] e : log) {
            sb2.append(e[0]).append("  ").append(e[1]);
            if (e[2].length() > 0) sb2.append("  (").append(e[2]).append(")");
            sb2.append('\n');
        }
        list.addView(label(sb2.length() == 0 ? L.t("Sem eventos.", "No events.") : sb2.toString(), 14, Theme.TEXT_SOFT));

        setContentView(sv);
    }

    /** Resumo da semana: minutos por dia (grafico), total x semana anterior, mais usados, horario mais comum. */
    private void weekSummary() {
        section(L.t("Resumo da semana", "Weekly summary"));
        try {
            long wall = System.currentTimeMillis();
            java.util.TimeZone tz = java.util.TimeZone.getDefault();
            long today = br.aninhaos.app.core.UsageStats.localDay(wall, tz.getOffset(wall));
            Db db = Db.get(this);
            br.aninhaos.app.core.UsageStats.Summary sm = br.aninhaos.app.core.UsageStats.summarize(today,
                    db.usageDaily(today - 13), db.usageHourly(today - 6));
            String[] wd = L.en() ? new String[]{"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"} : new String[]{"dom", "seg", "ter", "qua", "qui", "sex", "sáb"};
            String[] days = new String[7], dates = new String[7];
            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.add(java.util.Calendar.DAY_OF_MONTH, -6);
            for (int i = 0; i < 7; i++) {
                days[i] = i == 6 ? L.t("hoje", "today") : wd[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1];
                dates[i] = L.en() ? (cal.get(java.util.Calendar.MONTH) + 1) + "/" + cal.get(java.util.Calendar.DAY_OF_MONTH) : cal.get(java.util.Calendar.DAY_OF_MONTH) + "/" + (cal.get(java.util.Calendar.MONTH) + 1);
                cal.add(java.util.Calendar.DAY_OF_MONTH, 1);
            }
            list.addView(new WeekChart(this, sm.perDay, days, dates),
                    new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(this, 190)));
            if (sm.week < 60) {
                list.addView(label(L.t("Ainda sem uso registrado nesta semana.", "No usage recorded this week yet."), 17, Theme.TEXT_SOFT));
            } else {
                String prev = sm.prevWeek >= 60 ? L.t(" (semana anterior: ", " (previous week: ") + br.aninhaos.app.core.UsageStats.duration(sm.prevWeek) + ")" : "";
                list.addView(label(L.t("Nos últimos 7 dias: ", "Last 7 days: ") + br.aninhaos.app.core.UsageStats.duration(sm.week) + prev + ".", 18, Theme.TEXT));
                if (sm.activeDays > 0) {
                    list.addView(label(L.t("Média nos dias de uso: ", "Average on days of use: ") + br.aninhaos.app.core.UsageStats.duration(sm.week / sm.activeDays)
                            + L.t(" por dia (", " per day (") + sm.activeDays + L.t(" de 7 dias).", " of 7 days)."), 17, Theme.TEXT_SOFT));
                }
                StringBuilder top = new StringBuilder(L.t("Mais usados: ", "Most used: "));
                android.content.pm.PackageManager pm = getPackageManager();
                for (int i = 0; i < sm.top.size(); i++) {
                    br.aninhaos.app.core.UsageStats.Row r = sm.top.get(i);
                    String name = r.key;
                    if (name.startsWith("app:")) {
                        try { name = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(name.substring(4), 0))); }
                        catch (android.content.pm.PackageManager.NameNotFoundException e) { name = name.substring(4); }
                    } else {
                        name = br.aninhaos.app.core.UsageStats.label(name);
                    }
                    top.append(i == 0 ? "" : " · ").append(name).append(" ").append(br.aninhaos.app.core.UsageStats.duration(r.secs));
                }
                if (!sm.top.isEmpty()) list.addView(label(top.toString(), 17, Theme.TEXT_SOFT));
                if (sm.peakBucket >= 0) {
                    list.addView(label(L.t("Usa mais ", "Used mostly ") + br.aninhaos.app.core.UsageStats.bucketName(sm.peakBucket) + ".", 17, Theme.TEXT_SOFT));
                }
            }
            list.addView(label(L.t("Conta só o tempo de tela acesa nas telas do Aninha OS e nos jogos liberados. Fica só neste tablet (sem internet) e é apagado depois de 8 semanas.", "Counts only screen-on time in Aninha OS screens and allowed games. Stays on this tablet only (no internet) and is deleted after 8 weeks."), 14, Theme.TEXT_SOFT));
        } catch (RuntimeException e) {
            br.aninhaos.app.core.AppLog.w("resumo semanal", e);
            list.addView(label(L.t("Não foi possível montar o resumo agora.", "Could not build the summary right now."), 16, Theme.TEXT_SOFT));
        }
    }

    /** v0.9.0: idioma do sistema (portugues e o padrao). Vale na hora para todas as telas e falas. */
    private void language() {
        section("Idioma · Language");
        LinearLayout row = new LinearLayout(this);
        final boolean en = L.en();
        row.addView(button("Português", !en ? Theme.ORANGE_DARK : Theme.GREY_DARK, new View.OnClickListener() {
            @Override
            public void onClick(View v) { setLang(L.PT); }
        }));
        row.addView(button("English", en ? Theme.ORANGE_DARK : Theme.GREY_DARK, new View.OnClickListener() {
            @Override
            public void onClick(View v) { setLang(L.EN); }
        }));
        list.addView(row);
        list.addView(label(L.t("Textos do sistema, da Área dos pais e vozes dos jogos.", "System texts, the parents' area and game voices."), 15, Theme.TEXT_SOFT));
    }

    private void setLang(String lang) {
        if (lang.equals(L.code())) return;
        Prefs.setLang(this, lang);
        L.bump();
        Db.get(this).audit("IDIOMA", lang);
        build();
    }

    private void section(String title) {
        TextView t = label(title, 22, Theme.ORANGE_DARK);
        t.setPadding(0, Theme.dp(this, 22), 0, Theme.dp(this, 6));
        list.addView(t);
    }

    private TextView label(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(sp >= 20 ? Theme.BOLD : Theme.REGULAR);
        return t;
    }

    private Button button(String s, int color, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(17);
        b.setTextColor(Theme.WHITE);
        b.setTypeface(Theme.BOLD);
        b.setBackgroundColor(color);
        int ph = Theme.dp(this, 22);
        b.setPadding(ph, 0, ph, 0);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Theme.dp(this, 52));
        lp.setMargins(0, Theme.dp(this, 8), Theme.dp(this, 12), 0);
        b.setLayoutParams(lp);
        return b;
    }

    private WifiManager wifi() {
        return (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    }

    private void refreshWifi() {
        WifiManager wm = wifi();
        boolean on = wm != null && wm.isWifiEnabled();
        wifiState.setText(on ? L.t("Wi-Fi LIGADO (desliga sozinho 30 min depois de ligado aqui).", "Wi-Fi ON (turns itself off 30 min after being turned on here).") : L.t("Wi-Fi desligado (o Aninha OS funciona sem internet).", "Wi-Fi off (Aninha OS works without internet)."));
        wifiBtn.setText(on ? L.t("Desligar Wi-Fi agora", "Turn Wi-Fi off now") : L.t("Ligar Wi-Fi por 30 min", "Turn Wi-Fi on for 30 min"));
    }

    private void toggleWifi() {
        WifiManager wm = wifi();
        if (wm == null) return;
        boolean turnOn = !wm.isWifiEnabled();
        wm.setWifiEnabled(turnOn);
        if (turnOn) WifiOffReceiver.schedule(this); else WifiOffReceiver.cancel(this);
        Db.get(this).audit(turnOn ? "WIFI_ON" : "WIFI_OFF", null);
        handler.postDelayed(new Runnable() {
            @Override
            public void run() { refreshWifi(); }
        }, 1500);
        wifiState.setText(turnOn ? L.t("Ligando…", "Turning on…") : L.t("Desligando…", "Turning off…"));
    }

    @SuppressWarnings("deprecation")
    private String deviceInfo(File photos, File aninha) {
        StringBuilder s = new StringBuilder();
        s.append(L.t("Modelo: ", "Model: ")).append(Build.MODEL).append(" · Android ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        if (am != null) {
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            s.append(L.t("Memória RAM: ", "RAM: ")).append(mi.availMem / (1024 * 1024)).append(L.t(" MB livres de ", " MB free of "))
                    .append(mi.totalMem / (1024 * 1024)).append(" MB\n");
        }
        File data = Environment.getDataDirectory();
        s.append(L.t("Armazenamento interno: ", "Internal storage: ")).append(MediaStorage.human(MediaStorage.freeBytes(data))).append(L.t(" livres de ", " free of "))
                .append(MediaStorage.human(MediaStorage.totalBytes(data))).append('\n');
        if (aninha != null && MediaStorage.isOnSdCard(aninha)) {
            File sd = aninha.getParentFile();
            s.append(L.t("Cartão SD: ", "SD card: ")).append(MediaStorage.human(MediaStorage.freeBytes(sd))).append(L.t(" livres de ", " free of "))
                    .append(MediaStorage.human(MediaStorage.totalBytes(sd))).append('\n');
        } else {
            s.append(L.t("Cartão SD: não encontrado", "SD card: not found")).append("\n");
        }
        Intent bat = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (bat != null) {
            int l = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), sc = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int h = bat.getIntExtra(BatteryManager.EXTRA_HEALTH, 0);
            s.append(L.t("Bateria: ", "Battery: ")).append(sc > 0 ? l * 100 / sc : l).append("%")
                    .append(h == BatteryManager.BATTERY_HEALTH_GOOD ? L.t(" (saúde: boa)", " (health: good)") : (h > 0 ? L.t(" (saúde: verificar)", " (health: check)") : "")).append('\n');
        }
        try {
            String v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            s.append(L.t("Aninha OS versão ", "Aninha OS version ")).append(v);
        } catch (Exception ignored) { }
        return s.toString();
    }
}
