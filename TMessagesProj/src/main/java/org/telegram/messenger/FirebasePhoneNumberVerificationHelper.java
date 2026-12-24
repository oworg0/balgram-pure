package org.telegram.messenger;

import android.content.Context;

import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * No-op placeholder replacing Firebase Phone Number Verification in balGram Pure.
 */
public class FirebasePhoneNumberVerificationHelper {
    public static class SimInfo {
        public int slot;
        public String carrierName;
        public String phoneNumber;
    }

    public static class VerificationSupportResult {
        public boolean isSupported() { return false; }
        public int getSimSlot() { return 0; }
        public String getCarrierId() { return null; }
    }

    private FirebasePhoneNumberVerificationHelper() {
    }

    public static SimInfo getSimInfo(Context context, VerificationSupportResult result) {
        return new SimInfo();
    }

    public static void getVerificationSupportInfo(Utilities.Callback<List<VerificationSupportResult>> callback) {
        if (callback != null) {
            callback.run(Collections.emptyList());
        }
    }
}
