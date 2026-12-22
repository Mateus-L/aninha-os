package br.aninhaos.app.core;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;

/**
 * Base das telas infantis: tela cheia, teto de volume e teclas de volume respeitando o teto.
 * (No 4.2 nao existe modo imersivo; a barra de status some de vez na Fase 9, com a SystemUI desativada.)
 */
public abstract class KidActivity extends Activity {
    private int langVersion;

    @Override
    protected void onCreate(Bundle b) {
        Prefs.loadLang(this); // idioma escolhido na Area dos pais (v0.9.0)
        langVersion = L.version();
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LOW_PROFILE);
        setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
    }

    /**
     * Telas infantis respeitam o tempo de uso: com o tempo esgotado, abrem a tela de descanso.
     * A propria tela de descanso e a tela de bloqueio devolvem false.
     */
    protected boolean respectsTimeLimit() { return true; }

    /** Telas que tocam a trilha de fundo. Video, camera e o xilofone devolvem false. */
    protected boolean wantsMusic() { return true; }

    @Override
    protected void onResume() {
        super.onResume();
        if (langVersion != L.version()) { recreate(); return; } // idioma trocado na Area dos pais
        if (respectsTimeLimit() && br.aninhaos.app.lock.Bedtime.isNow(this)) {
            br.aninhaos.app.lock.BedtimeActivity.show(this); // hora de dormir vem antes do tempo de uso
        } else if (respectsTimeLimit() && br.aninhaos.app.lock.ScreenTime.isBlocked(this)) {
            br.aninhaos.app.lock.TimeUpActivity.show(this);
        }
        Sound.get(this).setMusicScale(1f); // a hora de dormir baixa a musica; as outras telas devolvem
        Prefs.enforceVolumeCap(this);
        Sound.get(this).screenResumed(wantsMusic());
    }

    @Override
    protected void onPause() {
        Sound.get(this).screenPaused();
        super.onPause();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP && Prefs.atVolumeCap(this)) {
            return true; // ja no teto: ignora
        }
        return super.onKeyDown(keyCode, event);
    }
}
