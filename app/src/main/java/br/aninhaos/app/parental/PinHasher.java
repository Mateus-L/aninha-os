package br.aninhaos.app.parental;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.spec.KeySpec;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Derivacao do PIN (ADR-004). Java puro, sem APIs Android: testavel na JVM.
 * - PBKDF2WithHmacSHA1: disponivel desde a API 10 (o SHA256 so existe na API 26).
 * - Salt de 16 bytes (SecureRandom), chave de 256 bits.
 * - Iteracoes calibradas no proprio aparelho (~400 ms) e guardadas junto com o hash.
 * - Comparacao em tempo constante feita aqui (nao depende do MessageDigest.isEqual antigo).
 */
public final class PinHasher {
    /** 4 digitos por escolha do responsavel (2026-11-27); o bloqueio progressivo compensa o espaco menor. */
    public static final int PIN_LENGTH = 4;
    /**
     * Tamanhos aceitos na VERIFICACAO. A v0.1 criava PIN de 6 digitos; a v0.2 passou a 4 sem migrar e o
     * PIN antigo ficou impossivel de digitar (bug de 2026-11-27). Agora o tamanho e salvo junto do PIN.
     */
    public static final int MIN_LENGTH = 4, MAX_LENGTH = 8;
    public static final int SALT_BYTES = 16;
    public static final int KEY_BITS = 256;
    public static final int MIN_ITERATIONS = 2_000;
    public static final int MAX_ITERATIONS = 200_000;

    private PinHasher() {}

    /** PIN novo: exatamente PIN_LENGTH digitos. */
    public static boolean isValidPin(String pin) {
        return isDigits(pin) && pin.length() == PIN_LENGTH;
    }

    /** Qualquer PIN que possa estar salvo (4 a 8 digitos). */
    public static boolean isDigits(String pin) {
        if (pin == null || pin.length() < MIN_LENGTH || pin.length() > MAX_LENGTH) return false;
        for (int i = 0; i < pin.length(); i++) {
            char ch = pin.charAt(i);
            if (ch < '0' || ch > '9') return false;
        }
        return true;
    }

    public static byte[] newSalt() {
        byte[] s = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(s);
        return s;
    }

    public static byte[] hash(String pin, byte[] salt, int iterations) throws GeneralSecurityException {
        if (!isDigits(pin)) throw new IllegalArgumentException("PIN invalido");
        if (salt == null || salt.length < SALT_BYTES) throw new IllegalArgumentException("salt invalido");
        char[] chars = pin.toCharArray();
        try {
            KeySpec spec = new PBEKeySpec(chars, salt, iterations, KEY_BITS);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
        } finally {
            java.util.Arrays.fill(chars, '\0');
        }
    }

    public static boolean verify(String pin, byte[] salt, int iterations, byte[] expected) throws GeneralSecurityException {
        if (!isDigits(pin)) return false;
        return constantTimeEquals(hash(pin, salt, iterations), expected);
    }

    public static boolean constantTimeEquals(byte[] a, byte[] b) {
        if (a == null || b == null) return false;
        int diff = a.length ^ b.length;
        int n = Math.min(a.length, b.length);
        for (int i = 0; i < n; i++) diff |= a[i] ^ b[i];
        return diff == 0;
    }

    /** Mede o custo no aparelho e escolhe as iteracoes para ~targetMs. */
    public static int calibrate(long targetMs) throws GeneralSecurityException {
        byte[] salt = newSalt();
        int probe = 2_000;
        long t0 = System.nanoTime();
        char[] z = new char[PIN_LENGTH];
        java.util.Arrays.fill(z, '0');
        hash(new String(z), salt, probe);
        long ms = Math.max(1, (System.nanoTime() - t0) / 1_000_000);
        long it = probe * targetMs / ms;
        return (int) Math.max(MIN_ITERATIONS, Math.min(MAX_ITERATIONS, it));
    }

    public static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) sb.append(String.format("%02x", x & 0xff));
        return sb.toString();
    }

    public static byte[] unhex(String s) {
        if (s == null || (s.length() % 2) != 0) return null;
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) {
            int hi = Character.digit(s.charAt(i * 2), 16), lo = Character.digit(s.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) return null;
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }
}
