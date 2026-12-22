package br.aninhaos.app.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;

/** Preferencias simples (modo privado). O PIN NAO fica aqui - ver parental.PinStore. */
public final class Prefs {
    private static final String FILE = "aninha_prefs";
    private static final String K_VOLUME_CAP = "volume_cap_pct";
    private static final String K_MUSIC = "music_on", K_SOUNDS = "sounds_on", K_VOICE = "voice_on";
    private static final String K_LANG = "lang", K_WELCOME = "welcome_seen";

    private Prefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static boolean musicOn(Context c) { return sp(c).getBoolean(K_MUSIC, true); }

    public static void setMusicOn(Context c, boolean on) { sp(c).edit().putBoolean(K_MUSIC, on).apply(); }

    public static boolean soundsOn(Context c) { return sp(c).getBoolean(K_SOUNDS, true); }

    public static void setSoundsOn(Context c, boolean on) { sp(c).edit().putBoolean(K_SOUNDS, on).apply(); }

    /** Voz dos avisos (tempo de uso). Padrao: ligada. */
    public static boolean voiceOn(Context c) { return sp(c).getBoolean(K_VOICE, true); }

    public static void setVoiceOn(Context c, boolean on) { sp(c).edit().putBoolean(K_VOICE, on).apply(); }

    /** Idioma: "pt" (padrao) ou "en" (v0.9.0, Area dos pais). */
    public static String lang(Context c) { return sp(c).getString(K_LANG, L.PT); }

    public static void setLang(Context c, String lang) {
        sp(c).edit().putString(K_LANG, L.EN.equals(lang) ? L.EN : L.PT).commit();
        loadLang(c);
    }

    /** Aplica o idioma salvo em L (chamado ao criar cada tela e o servico). */
    public static void loadLang(Context c) { L.setEnglish(L.EN.equals(lang(c))); }

    /** O aviso de boas-vindas (como chegar na Area dos pais) ja foi visto? */
    public static boolean welcomeSeen(Context c) { return sp(c).getBoolean(K_WELCOME, false); }

    public static void setWelcomeSeen(Context c) { sp(c).edit().putBoolean(K_WELCOME, true).apply(); }

    /** Teto de volume em % (padrao 70%: protege a audicao, ainda audivel). */
    public static int volumeCapPct(Context c) {
        return sp(c).getInt(K_VOLUME_CAP, 70);
    }

    public static void setVolumeCapPct(Context c, int pct) {
        sp(c).edit().putInt(K_VOLUME_CAP, Math.max(10, Math.min(100, pct))).apply();
    }

    /** Aplica o teto de volume ao fluxo de midia, se o volume atual estiver acima. */
    public static void enforceVolumeCap(Context c) {
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return;
        int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int cap = Math.max(1, Math.round(max * volumeCapPct(c) / 100f));
        if (am.getStreamVolume(AudioManager.STREAM_MUSIC) > cap) {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, cap, 0);
        }
    }

    /** true se a tecla de volume deve ser consumida (ja esta no teto). */
    public static boolean atVolumeCap(Context c) {
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return false;
        int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        int cap = Math.max(1, Math.round(max * volumeCapPct(c) / 100f));
        return am.getStreamVolume(AudioManager.STREAM_MUSIC) >= cap;
    }
}
