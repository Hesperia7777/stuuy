package tw.tama.study;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class NotifyReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) {
            Notifier.schedule(c);
            return;
        }
        if (!Notifier.A_NOTIFY.equals(a)) return;
        String kind = i.getStringExtra("kind");
        if (!Notifier.shouldShow(c, kind, i.getStringExtra("date"))) return;
        int id = "water".equals(kind) ? 2 : "pet".equals(kind) ? 3 : (int) (System.currentTimeMillis() % 100000) + 10;
        Notifier.show(c, i.getStringExtra("title"), i.getStringExtra("text"), id);
    }
}
