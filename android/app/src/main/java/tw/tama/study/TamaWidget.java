package tw.tama.study;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class TamaWidget extends AppWidgetProvider {
    static final String A_TOGGLE = "tw.tama.study.TOGGLE";
    static final String A_DRINK = "tw.tama.study.DRINK";
    static final int[] ROWS = {R.id.w_t1, R.id.w_t2, R.id.w_t3, R.id.w_t4, R.id.w_t5};
    private static final int FLAGS = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
    private static final String[] WD = {"日", "一", "二", "三", "四", "五", "六"};

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        RemoteViews v = build(c);
        for (int id : ids) m.updateAppWidget(id, v);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        super.onReceive(c, i);
        String a = i.getAction();
        if (A_TOGGLE.equals(a)) {
            toggle(c, i.getStringExtra("id"), i.getStringExtra("date"));
            refreshAll(c);
        } else if (A_DRINK.equals(a)) {
            drink(c);
            refreshAll(c);
        }
    }

    static void refreshAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, TamaWidget.class));
        if (ids == null || ids.length == 0) return;
        RemoteViews v = build(c);
        for (int id : ids) m.updateAppWidget(id, v);
    }

    private static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private static String nowHm() {
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
    }

    private static JSONObject load(Context c) {
        String raw = Store.getData(c);
        if (raw == null) return null;
        try {
            JSONObject d = new JSONObject(raw);
            return today().equals(d.optString("date")) ? d : null;
        } catch (JSONException e) {
            return null;
        }
    }

    private static void toggle(Context c, String id, String date) {
        JSONObject d = load(c);
        if (d == null || id == null) return;
        try {
            JSONArray ts = d.getJSONArray("tasks");
            for (int k = 0; k < ts.length(); k++) {
                JSONObject t = ts.getJSONObject(k);
                if (id.equals(t.optString("id"))) {
                    t.put("done", !t.optBoolean("done"));
                    Store.setData(c, d.toString());
                    JSONObject a = new JSONObject();
                    a.put("t", "toggle");
                    a.put("id", id);
                    a.put("date", date != null ? date : today());
                    Store.addAction(c, a);
                    return;
                }
            }
        } catch (JSONException ignored) {
        }
    }

    private static void drink(Context c) {
        JSONObject d = load(c);
        if (d == null) return;
        try {
            JSONObject w = d.getJSONObject("water");
            int n = w.optInt("n"), g = w.optInt("g", 3);
            if (n >= g) return;
            w.put("n", n + 1);
            Store.setData(c, d.toString());
            JSONObject a = new JSONObject();
            a.put("t", "drink");
            a.put("date", today());
            Store.addAction(c, a);
        } catch (JSONException ignored) {
        }
    }

    private static PendingIntent openApp(Context c, int code, String go) {
        Intent i = new Intent(c, MainActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (go != null) i.putExtra("go", go);
        return PendingIntent.getActivity(c, code, i, FLAGS);
    }

    private static PendingIntent broadcast(Context c, int code, String action, String id, String date) {
        Intent i = new Intent(c, TamaWidget.class);
        i.setAction(action);
        i.setData(Uri.parse("tama://" + action + "/" + code));
        if (id != null) i.putExtra("id", id);
        if (date != null) i.putExtra("date", date);
        return PendingIntent.getBroadcast(c, code, i, FLAGS);
    }

    static RemoteViews build(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setOnClickPendingIntent(R.id.w_head, openApp(c, 1, null));
        v.setOnClickPendingIntent(R.id.w_class, openApp(c, 2, "cal"));
        v.setOnClickPendingIntent(R.id.w_pet, openApp(c, 3, "room"));

        JSONObject d = load(c);
        Calendar cal = Calendar.getInstance();
        String label = (cal.get(Calendar.MONTH) + 1) + "/" + cal.get(Calendar.DAY_OF_MONTH) + " 星期" + WD[cal.get(Calendar.DAY_OF_WEEK) - 1];

        if (d == null) {
            v.setTextViewText(R.id.w_date, label);
            v.setTextViewText(R.id.w_class, "點這裡打開 App，更新今天的資料");
            v.setOnClickPendingIntent(R.id.w_class, openApp(c, 2, null));
            for (int r : ROWS) v.setViewVisibility(r, View.GONE);
            v.setTextViewText(R.id.w_water, "喝水 –");
            v.setViewVisibility(R.id.w_drink, View.GONE);
            v.setTextViewText(R.id.w_pet, "");
            return v;
        }

        String hol = d.optString("hol");
        v.setTextViewText(R.id.w_date, d.optString("label", label) + (hol.isEmpty() ? "" : "・" + hol));
        v.setTextViewText(R.id.w_stars, "★ " + d.optInt("stars"));

        // 下一堂課
        String now = nowHm(), clsText = "今天沒有課";
        JSONArray cls = d.optJSONArray("cls");
        if (cls != null && cls.length() > 0) {
            clsText = "今天的課都上完了";
            for (int k = 0; k < cls.length(); k++) {
                JSONObject o = cls.optJSONObject(k);
                if (o == null) continue;
                if (o.optString("end").compareTo(now) > 0) {
                    boolean inClass = o.optString("start").compareTo(now) <= 0;
                    String room = o.optString("room");
                    clsText = (inClass ? "上課中・" : "下一堂・") + o.optString("start") + " " + o.optString("name") + (room.isEmpty() ? "" : "（" + room + "）");
                    break;
                }
            }
        }
        v.setTextViewText(R.id.w_class, clsText);

        // 任務
        JSONArray ts = d.optJSONArray("tasks");
        int shown = 0;
        if (ts != null) {
            for (int k = 0; k < ts.length() && shown < ROWS.length; k++) {
                JSONObject t = ts.optJSONObject(k);
                if (t == null) continue;
                boolean done = t.optBoolean("done");
                String text = (done ? "☑ " : "☐ ") + t.optString("start") + "  " + t.optString("title") + (t.optBoolean("req", true) ? "" : "（選做）");
                int row = ROWS[shown];
                v.setViewVisibility(row, View.VISIBLE);
                v.setTextViewText(row, text);
                v.setTextColor(row, done ? 0xFFB7A08C : 0xFF5A3D2B);
                v.setOnClickPendingIntent(row, broadcast(c, 100 + shown, A_TOGGLE, t.optString("id"), d.optString("date")));
                shown++;
            }
        }
        for (int k = shown; k < ROWS.length; k++) v.setViewVisibility(ROWS[k], View.GONE);
        if (shown == 0) {
            v.setViewVisibility(ROWS[0], View.VISIBLE);
            v.setTextViewText(ROWS[0], "今天沒有學習任務");
            v.setTextColor(ROWS[0], 0xFF9A7B62);
            v.setOnClickPendingIntent(ROWS[0], openApp(c, 4, "today"));
        }

        // 喝水
        JSONObject w = d.optJSONObject("water");
        int n = w != null ? w.optInt("n") : 0, g = w != null ? w.optInt("g", 3) : 3;
        v.setTextViewText(R.id.w_water, "喝水 " + n + "/" + g + (n >= g ? "  喝夠了！" : ""));
        v.setViewVisibility(R.id.w_drink, n >= g ? View.GONE : View.VISIBLE);
        v.setOnClickPendingIntent(R.id.w_drink, broadcast(c, 200, A_DRINK, null, null));

        // 寵物
        JSONObject p = d.optJSONObject("pet");
        if (p != null) {
            int f = p.optInt("f"), h = p.optInt("h");
            v.setTextViewText(R.id.w_pet, p.optString("name") + "・飽足 " + f + "・開心 " + h + (p.optBoolean("sick") ? "・生病了！" : ""));
            v.setProgressBar(R.id.w_pf, 100, f, false);
            v.setProgressBar(R.id.w_ph, 100, h, false);
        }
        return v;
    }
}
