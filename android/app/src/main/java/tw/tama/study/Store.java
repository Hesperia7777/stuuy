package tw.tama.study;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** 小工具顯示的資料，以及在小工具上按過、還沒交給 App 處理的動作 */
final class Store {
    private Store() {
    }

    static SharedPreferences p(Context c) {
        return c.getSharedPreferences("tama", Context.MODE_PRIVATE);
    }

    static String getData(Context c) {
        return p(c).getString("data", null);
    }

    static void setData(Context c, String json) {
        p(c).edit().putString("data", json).commit();
    }

    static String getNotifs(Context c) {
        return p(c).getString("notifs", "[]");
    }

    static void setNotifs(Context c, String json) {
        p(c).edit().putString("notifs", json).commit();
    }

    static synchronized void addAction(Context c, JSONObject a) {
        try {
            JSONArray q = new JSONArray(p(c).getString("q", "[]"));
            q.put(a);
            p(c).edit().putString("q", q.toString()).commit();
        } catch (JSONException ignored) {
        }
    }

    static synchronized String takeActions(Context c) {
        String q = p(c).getString("q", "[]");
        p(c).edit().putString("q", "[]").commit();
        return q;
    }
}
