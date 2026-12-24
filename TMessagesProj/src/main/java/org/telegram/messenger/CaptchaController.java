package org.telegram.messenger;

import org.telegram.tgnet.ConnectionsManager;

/**
 * No-op CaptchaController replacing Google reCAPTCHA in balGram Pure.
 */
public class CaptchaController {
    public static void request(int currentAccount, int requestToken, int generation, String action, String key_id) {
        ConnectionsManager.native_receivedCaptchaResult(currentAccount, requestToken, generation, "RECAPTCHA_FAILED_DISABLED");
    }
}
