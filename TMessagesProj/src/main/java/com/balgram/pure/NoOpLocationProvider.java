package com.balgram.pure;

import android.content.Context;
import android.location.Location;

import androidx.core.util.Consumer;

import org.telegram.messenger.ILocationServiceProvider;

/**
 * Safe no-op implementation of {@link ILocationServiceProvider} used when
 * Google Play Services Location is removed in balGram Pure.
 */
public class NoOpLocationProvider implements ILocationServiceProvider {

    @Override
    public void init(Context context) {
    }

    @Override
    public ILocationRequest onCreateLocationRequest() {
        return new NoOpLocationRequest();
    }

    @Override
    public void getLastLocation(Consumer<Location> callback) {
        if (callback != null) {
            callback.accept(null);
        }
    }

    @Override
    public void requestLocationUpdates(ILocationRequest request, ILocationListener locationListener) {
    }

    @Override
    public void removeLocationUpdates(ILocationListener locationListener) {
    }

    @Override
    public void checkLocationSettings(ILocationRequest request, Consumer<Integer> callback) {
        if (callback != null) {
            callback.accept(STATUS_SETTINGS_CHANGE_UNAVAILABLE);
        }
    }

    @Override
    public IMapApiClient onCreateLocationServicesAPI(
            Context context,
            IAPIConnectionCallbacks connectionCallbacks,
            IAPIOnConnectionFailedListener failedListener
    ) {
        return new NoOpMapApiClient();
    }

    @Override
    public boolean checkServices() {
        return false;
    }

    private static final class NoOpLocationRequest implements ILocationRequest {
        @Override public void setPriority(int priority) {}
        @Override public void setInterval(long interval) {}
        @Override public void setFastestInterval(long interval) {}
    }

    private static final class NoOpMapApiClient implements IMapApiClient {
        @Override public void connect() {}
        @Override public void disconnect() {}
    }
}
