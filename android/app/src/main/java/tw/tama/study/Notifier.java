package tw.tama.study;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** 依網頁算好的時間表排鬧鐘，時間到時由 NotifyReceiver 跳通知 */
final class Notifier {
    static final String CH = "tama";
    static final String A_NOTIFY = "tw.tama.study.NOTIFY";
    private static final int MAX = 60;

    private Notifier() {
    }

    private static Intent alarmIntent(Context c, int n) {
        Intent it = new Intent(c, NotifyReceiver.class);
        it.setAction(A_NOTIFY);
        it.setData(Uri.parse("tama://n/" + n));
        return it;
    }

    static void schedule(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        int prev = Store.p(c).getInt("ncount", 0);
        for (int i = 0; i < prev; i++) {
            PendingIntent old = PendingIntent.getBroadcast(c, 1000 + i, alarmIntent(c, i), PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (old != null) {
                am.cancel(old);
                old.cancel();
            }
        }
        JSONArray a;
        try {
            a = new JSONArray(Store.getNotifs(c));
        } catch (JSONException e) {
            a = new JSONArray();
        }
        long now = System.currentTimeMillis();
        boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        int n = 0;
        for (int i = 0; i < a.length() && n < MAX; i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            long at = o.optLong("at");
            if (at <= now) continue;
            Intent it = alarmIntent(c, n);
            it.putExtra("kind", o.optString("kind"));
            it.putExtra("title", o.optString("title"));
            it.putExtra("text", o.optString("text"));
            it.putExtra("date", o.optString("date"));
            PendingIntent pi = PendingIntent.getBroadcast(c, 1000 + n, it, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            n++;
        }
        Store.p(c).edit().putInt("ncount", n).apply();
    }

    /** 時間到時再確認一次：水已經喝夠、寵物已經餵過就不吵 */
    static boolean shouldShow(Context c, String kind, String date) {
        String raw = Store.getData(c);
        if (raw == null) return true;
        try {
            JSONObject d = new JSONObject(raw);
            if ("water".equals(kind)) {
                JSONObject w = d.optJSONObject("water");
                if (w != null && date != null && date.equals(d.optString("date")) && w.optInt("n") >= w.optInt("g", 3)) return false;
            } else if ("pet".equals(kind)) {
                JSONObject p = d.optJSONObject("pet");
                if (p != null && p.has("t")) {
                    double hrs = (System.currentTimeMillis() - p.optLong("t")) / 3600000.0;
                    if (p.optDouble("f") - 4 * hrs > 26) return false;
                }
            }
        } catch (JSONException ignored) {
        }
        return true;
    }

    static void show(Context c, String title, String text, int id) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        if (nm.getNotificationChannel(CH) == null) {
            nm.createNotificationChannel(new NotificationChannel(CH, "學習提醒", NotificationManager.IMPORTANCE_DEFAULT));
        }
        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 5, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification nt = new Notification.Builder(c, CH)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build();
        nm.notify(id, nt);
    }
}
