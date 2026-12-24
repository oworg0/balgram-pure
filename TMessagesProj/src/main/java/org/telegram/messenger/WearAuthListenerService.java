package org.telegram.messenger;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/**
 * No-op WearAuthListenerService replacing GMS Wearable in balGram Pure.
 */
public class WearAuthListenerService extends Service {
    public static final String PATH_OFFER = "/tg-wear-auth/offer";
    public static final String PATH_CANCEL = "/tg-wear-auth/cancel";

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
