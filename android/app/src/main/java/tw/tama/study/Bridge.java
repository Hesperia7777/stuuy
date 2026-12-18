package tw.tama.study;

import android.content.Context;
import android.webkit.JavascriptInterface;

/** 網頁（window.TamaAndroid）和小工具之間傳資料 */
public class Bridge {
    private final Context ctx;

    Bridge(Context c) {
        ctx = c.getApplicationContext();
    }

    @JavascriptInterface
    public void updateWidget(String json) {
        Store.setData(ctx, json);
        TamaWidget.refreshAll(ctx);
    }

    @JavascriptInterface
    public void scheduleNotifs(String json) {
        Store.setNotifs(ctx, json);
        Notifier.schedule(ctx);
    }

    @JavascriptInterface
    public String takeActions() {
        return Store.takeActions(ctx);
    }
}
