package br.aninhaos.app.core;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Banco local (ADR-007). Uma instancia por processo.
 * Tabelas:
 *  - allowed_apps: biblioteca de jogos autorizados (PK no pacote impede duplicidade).
 *  - audit_log: eventos administrativos (rotacao em 500). Nunca guarda PIN nem caminho de foto.
 *  - media_progress: "continuar de onde parou" dos videos.
 *  - usage_daily / usage_hour (v2): segundos de tela acesa por tela/jogo e por hora do dia, para o resumo
 *    semanal da Area dos pais. So duracao (nada de conteudo); apagado com 8 semanas (UsageStats.KEEP_DAYS).
 */
public final class Db extends SQLiteOpenHelper {
    private static final String NAME = "aninha.db";
    private static final int VERSION = 2;
    private static final int AUDIT_MAX = 500;
    /** 4 na 1a pagina (junto dos joguinhos do Aninha) + 8 por pagina seguinte. */
    public static final int MAX_GAMES = 20;

    private static Db instance;

    public static synchronized Db get(Context c) {
        if (instance == null) instance = new Db(c.getApplicationContext());
        return instance;
    }

    private Db(Context c) {
        super(c, NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE allowed_apps (package_name TEXT PRIMARY KEY, sort_order INTEGER NOT NULL DEFAULT 0,"
                + " enabled INTEGER NOT NULL DEFAULT 1, added_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE audit_log (id INTEGER PRIMARY KEY AUTOINCREMENT, ts INTEGER NOT NULL,"
                + " event TEXT NOT NULL, detail TEXT)");
        db.execSQL("CREATE TABLE media_progress (media_key TEXT PRIMARY KEY, position_ms INTEGER NOT NULL,"
                + " duration_ms INTEGER NOT NULL DEFAULT 0, updated_at INTEGER NOT NULL)");
        createUsage(db);
    }

    private static void createUsage(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS usage_daily (day INTEGER NOT NULL, key TEXT NOT NULL,"
                + " secs INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (day, key))");
        db.execSQL("CREATE TABLE IF NOT EXISTS usage_hour (day INTEGER NOT NULL, hour INTEGER NOT NULL,"
                + " secs INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (day, hour))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        // Migracoes sem DROP de dados.
        if (oldV < 2) createUsage(db);
    }

    // ---------- Biblioteca de jogos ----------

    public List<String> allowedPackages() {
        List<String> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query("allowed_apps", new String[]{"package_name"},
                "enabled=1", null, null, null, "sort_order ASC, added_at ASC");
        try {
            while (c.moveToNext()) out.add(c.getString(0));
        } finally {
            c.close();
        }
        return out;
    }

    /** @return false se a biblioteca ja esta cheia (MAX_GAMES). */
    public boolean addApp(String pkg) {
        if (allowedPackages().size() >= MAX_GAMES) return false;
        ContentValues v = new ContentValues();
        v.put("package_name", pkg);
        v.put("sort_order", allowedPackages().size());
        v.put("enabled", 1);
        v.put("added_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("allowed_apps", null, v, SQLiteDatabase.CONFLICT_IGNORE);
        return true;
    }

    public void removeApp(String pkg) {
        getWritableDatabase().delete("allowed_apps", "package_name=?", new String[]{pkg});
    }

    // ---------- Auditoria ----------

    public void audit(String event, String detail) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("ts", System.currentTimeMillis());
        v.put("event", event);
        v.put("detail", detail);
        db.insert("audit_log", null, v);
        db.execSQL("DELETE FROM audit_log WHERE id NOT IN (SELECT id FROM audit_log ORDER BY id DESC LIMIT " + AUDIT_MAX + ")");
    }

    public List<String[]> recentAudit(int limit) {
        List<String[]> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT ts, event, IFNULL(detail,'') FROM audit_log ORDER BY id DESC LIMIT " + Math.max(1, limit), null);
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.US);
            while (c.moveToNext()) {
                out.add(new String[]{f.format(new java.util.Date(c.getLong(0))), c.getString(1), c.getString(2)});
            }
        } finally {
            c.close();
        }
        return out;
    }

    // ---------- Uso (resumo semanal) ----------

    /** Soma segundos de uso numa tela/jogo (upsert idempotente por dia+chave e dia+hora, numa transacao). */
    public void addUsage(long day, int hour, String key, long secs) {
        if (secs <= 0 || key == null || key.isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.execSQL("INSERT OR IGNORE INTO usage_daily(day, key, secs) VALUES (?, ?, 0)", new Object[]{day, key});
            db.execSQL("UPDATE usage_daily SET secs = secs + ? WHERE day = ? AND key = ?", new Object[]{secs, day, key});
            db.execSQL("INSERT OR IGNORE INTO usage_hour(day, hour, secs) VALUES (?, ?, 0)", new Object[]{day, hour});
            db.execSQL("UPDATE usage_hour SET secs = secs + ? WHERE day = ? AND hour = ?", new Object[]{secs, day, hour});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /** Linhas por (dia, chave) a partir de fromDay. */
    public List<UsageStats.Row> usageDaily(long fromDay) {
        List<UsageStats.Row> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT day, key, secs FROM usage_daily WHERE day >= ?",
                new String[]{String.valueOf(fromDay)});
        try {
            while (c.moveToNext()) out.add(new UsageStats.Row(c.getLong(0), c.getString(1), c.getLong(2)));
        } finally {
            c.close();
        }
        return out;
    }

    /** Linhas por (dia, hora) a partir de fromDay (hora vai no campo key, em texto). */
    public List<UsageStats.Row> usageHourly(long fromDay) {
        List<UsageStats.Row> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT day, hour, secs FROM usage_hour WHERE day >= ?",
                new String[]{String.valueOf(fromDay)});
        try {
            while (c.moveToNext()) out.add(new UsageStats.Row(c.getLong(0), String.valueOf(c.getInt(1)), c.getLong(2)));
        } finally {
            c.close();
        }
        return out;
    }

    /** Apaga o uso mais antigo que beforeDay (retencao). */
    public void pruneUsage(long beforeDay) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("usage_daily", "day < ?", new String[]{String.valueOf(beforeDay)});
        db.delete("usage_hour", "day < ?", new String[]{String.valueOf(beforeDay)});
    }

    // ---------- Progresso de videos ----------

    public long videoPosition(String key) {
        Cursor c = getReadableDatabase().query("media_progress", new String[]{"position_ms"},
                "media_key=?", new String[]{key}, null, null, null);
        try {
            return c.moveToFirst() ? c.getLong(0) : 0L;
        } finally {
            c.close();
        }
    }

    public void saveVideoPosition(String key, long posMs, long durMs) {
        ContentValues v = new ContentValues();
        v.put("media_key", key);
        v.put("position_ms", posMs);
        v.put("duration_ms", durMs);
        v.put("updated_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("media_progress", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
