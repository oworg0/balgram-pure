package com.balgram.pure;

import org.telegram.messenger.PushListenerController;
import org.telegram.messenger.SharedConfig;

/**
 * Native push provider stub for balGram Pure.
 * Disables FCM/GMS push registration so Telegram relies on its built-in
 * native NotificationsService / MTProto connection for notifications.
 */
public final class NoOpPushProvider implements PushListenerController.IPushListenerServiceProvider {
    public static final NoOpPushProvider INSTANCE = new NoOpPushProvider();

    private NoOpPushProvider() {
    }

    @Override
    public boolean hasServices() {
        return false;
    }

    @Override
    public String getLogTitle() {
        return "balGram Pure Native Push";
    }

    @Override
    public void onRequestPushToken() {
        SharedConfig.pushStringStatus = "__NO_GOOGLE_PLAY_SERVICES__";
        PushListenerController.sendRegistrationToServer(getPushType(), null);
    }

    @Override
    public int getPushType() {
        return PushListenerController.PUSH_TYPE_FIREBASE;
    }
}
