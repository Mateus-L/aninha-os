package br.aninhaos.app.parental;

import android.app.Activity;
import br.aninhaos.app.core.L;
import br.aninhaos.app.core.Prefs;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import br.aninhaos.app.core.Db;
import br.aninhaos.app.core.Theme;

/** Escolha dos jogos da biblioteca entre os apps instalados (sem baixar nada). */
public class AppPickerActivity extends Activity {

    private static final class AppRow {
        String pkg, label;
        Drawable icon;
    }

    private static final Set<String> EXCLUDED = br.aninhaos.app.library.GamePolicy.EXCLUDED;

    private final List<AppRow> apps = new ArrayList<>();
    private final Set<String> allowed = new HashSet<>();

    @Override
    protected void onCreate(Bundle b) {
        Prefs.loadLang(this);
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Theme.BG);
        int p = Theme.dp(this, 20);
        root.setPadding(p, p, p, 0);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = new TextView(this);
        String who = br.aninhaos.app.core.Family.get(this).child;
        t.setText(who.length() > 0
                ? L.t("Marque os jogos que " + who + " pode usar (até ", "Check the games " + who + " can use (up to ") + Db.MAX_GAMES + ")"
                : L.t("Marque os jogos que a criança pode usar (até ", "Check the games the child can use (up to ") + Db.MAX_GAMES + ")");
        t.setTextSize(22);
        t.setTypeface(Theme.BOLD);
        t.setTextColor(Theme.TEXT);
        header.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView done = new TextView(this);
        done.setText(L.t("Pronto", "Done"));
        done.setTextSize(18);
        done.setTypeface(Theme.BOLD);
        done.setTextColor(Theme.WHITE);
        done.setBackgroundColor(Theme.ORANGE);
        done.setGravity(Gravity.CENTER);
        done.setPadding(p, 0, p, 0);
        header.addView(done, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Theme.dp(this, 48)));
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { finish(); }
        });
        root.addView(header);

        ListView lv = new ListView(this);
        root.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        loadApps();
        allowed.addAll(Db.get(this).allowedPackages());
        lv.setAdapter(new Adapter());
    }

    private void loadApps() {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris = pm.queryIntentActivities(main, 0);
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : ris) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || EXCLUDED.contains(pkg) || !seen.add(pkg)) continue;
            AppRow r = new AppRow();
            r.pkg = pkg;
            r.label = String.valueOf(ri.loadLabel(pm));
            r.icon = ri.loadIcon(pm);
            apps.add(r);
        }
        Collections.sort(apps, new Comparator<AppRow>() {
            @Override
            public int compare(AppRow a, AppRow b) { return a.label.compareToIgnoreCase(b.label); }
        });
    }

    private void toggle(AppRow r, CheckBox cb) {
        Db db = Db.get(this);
        if (allowed.contains(r.pkg)) {
            db.removeApp(r.pkg);
            allowed.remove(r.pkg);
            db.audit("APP_REMOVED", r.pkg);
        } else {
            if (!db.addApp(r.pkg)) {
                Toast.makeText(this, L.t("Limite de ", "Limit of ") + Db.MAX_GAMES + L.t(" jogos. Desmarque um antes.", " games. Uncheck one first."), Toast.LENGTH_LONG).show();
                cb.setChecked(false);
                return;
            }
            allowed.add(r.pkg);
            db.audit("APP_ADDED", r.pkg);
        }
        cb.setChecked(allowed.contains(r.pkg));
    }

    private class Adapter extends BaseAdapter {
        @Override
        public int getCount() { return apps.size(); }

        @Override
        public Object getItem(int i) { return apps.get(i); }

        @Override
        public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View convert, ViewGroup parent) {
            final AppRow r = apps.get(i);
            LinearLayout row = new LinearLayout(AppPickerActivity.this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int p = Theme.dp(AppPickerActivity.this, 10);
            row.setPadding(p, p, p, p);
            ImageView iv = new ImageView(AppPickerActivity.this);
            iv.setImageDrawable(r.icon);
            int s = Theme.dp(AppPickerActivity.this, 48);
            row.addView(iv, new LinearLayout.LayoutParams(s, s));
            TextView tv = new TextView(AppPickerActivity.this);
            tv.setText(r.label + "\n" + r.pkg);
            tv.setTextSize(16);
            tv.setTextColor(Theme.TEXT);
            tv.setPadding(p * 2, 0, 0, 0);
            row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            final CheckBox cb = new CheckBox(AppPickerActivity.this);
            cb.setChecked(allowed.contains(r.pkg));
            cb.setClickable(false);
            row.addView(cb);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) { toggle(r, cb); }
            });
            return row;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        br.aninhaos.app.lock.Guard.adminResumed();
    }

    @Override
    protected void onPause() {
        br.aninhaos.app.lock.Guard.adminPaused();
        super.onPause();
    }
}
