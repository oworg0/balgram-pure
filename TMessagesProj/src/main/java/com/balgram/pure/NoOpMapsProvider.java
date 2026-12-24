package com.balgram.pure;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Point;
import android.location.Location;
import android.os.Bundle;
import android.view.View;

import androidx.core.util.Consumer;

import org.telegram.messenger.IMapsProvider;

import java.util.List;

/**
 * Safe no-op implementation of {@link IMapsProvider} used when Google Play Services
 * and proprietary Google Maps SDK are removed in balGram Pure.
 */
public class NoOpMapsProvider implements IMapsProvider {

    @Override
    public void initializeMaps(Context context) {
    }

    @Override
    public IMapView onCreateMapView(Context context) {
        return new NoOpMapView(context);
    }

    @Override
    public IMarkerOptions onCreateMarkerOptions() {
        return new NoOpMarkerOptions();
    }

    @Override
    public ICircleOptions onCreateCircleOptions() {
        return new NoOpCircleOptions();
    }

    @Override
    public ILatLngBoundsBuilder onCreateLatLngBoundsBuilder() {
        return new NoOpLatLngBoundsBuilder();
    }

    @Override
    public ICameraUpdate newCameraUpdateLatLng(LatLng latLng) {
        return new NoOpCameraUpdate();
    }

    @Override
    public ICameraUpdate newCameraUpdateLatLngZoom(LatLng latLng, float zoom) {
        return new NoOpCameraUpdate();
    }

    @Override
    public ICameraUpdate newCameraUpdateLatLngBounds(ILatLngBounds bounds, int padding) {
        return new NoOpCameraUpdate();
    }

    @Override
    public IMapStyleOptions loadRawResourceStyle(Context context, int resId) {
        return new NoOpMapStyleOptions();
    }

    @Override
    public String getMapsAppPackageName() {
        return "";
    }

    @Override
    public int getInstallMapsString() {
        return 0;
    }

    private static final class NoOpCameraUpdate implements ICameraUpdate {}
    private static final class NoOpMapStyleOptions implements IMapStyleOptions {}

    private static final class NoOpUISettings implements IUISettings {
        @Override public void setZoomControlsEnabled(boolean enabled) {}
        @Override public void setMyLocationButtonEnabled(boolean enabled) {}
        @Override public void setCompassEnabled(boolean enabled) {}
    }

    private static final class NoOpProjection implements IProjection {
        @Override
        public Point toScreenLocation(LatLng latLng) {
            return new Point(0, 0);
        }
    }

    private static final class NoOpMarker implements IMarker {
        private Object tag;
        private LatLng position = new LatLng(0, 0);

        @Override public Object getTag() { return tag; }
        @Override public void setTag(Object tag) { this.tag = tag; }
        @Override public LatLng getPosition() { return position; }
        @Override public void setPosition(LatLng latLng) { if (latLng != null) this.position = latLng; }
        @Override public void setRotation(float rotation) {}
        @Override public void setIcon(Bitmap bitmap) {}
        @Override public void setIcon(int resId) {}
        @Override public void remove() {}
    }

    private static final class NoOpMarkerOptions implements IMarkerOptions {
        @Override public IMarkerOptions position(LatLng latLng) { return this; }
        @Override public IMarkerOptions icon(Bitmap bitmap) { return this; }
        @Override public IMarkerOptions icon(int resId) { return this; }
        @Override public IMarkerOptions anchor(float lat, float lng) { return this; }
        @Override public IMarkerOptions title(String title) { return this; }
        @Override public IMarkerOptions snippet(String snippet) { return this; }
        @Override public IMarkerOptions flat(boolean flat) { return this; }
    }

    private static final class NoOpCircle implements ICircle {
        private double radius;

        @Override public void setStrokeColor(int color) {}
        @Override public void setFillColor(int color) {}
        @Override public void setRadius(double radius) { this.radius = radius; }
        @Override public double getRadius() { return radius; }
        @Override public void setCenter(LatLng latLng) {}
        @Override public void remove() {}
    }

    private static final class NoOpCircleOptions implements ICircleOptions {
        @Override public ICircleOptions center(LatLng latLng) { return this; }
        @Override public ICircleOptions radius(double radius) { return this; }
        @Override public ICircleOptions strokeColor(int color) { return this; }
        @Override public ICircleOptions fillColor(int color) { return this; }
        @Override public ICircleOptions strokePattern(List<PatternItem> patternItems) { return this; }
        @Override public ICircleOptions strokeWidth(int width) { return this; }
    }

    private static final class NoOpLatLngBounds implements ILatLngBounds {
        @Override
        public LatLng getCenter() {
            return new LatLng(0, 0);
        }
    }

    private static final class NoOpLatLngBoundsBuilder implements ILatLngBoundsBuilder {
        @Override public ILatLngBoundsBuilder include(LatLng latLng) { return this; }
        @Override public ILatLngBounds build() { return new NoOpLatLngBounds(); }
    }

    private static final class NoOpMap implements IMap {
        private final IUISettings uiSettings = new NoOpUISettings();
        private final IProjection projection = new NoOpProjection();

        @Override public void setMapType(int mapType) {}
        @Override public void animateCamera(ICameraUpdate update) {}
        @Override public void animateCamera(ICameraUpdate update, ICancelableCallback callback) {
            if (callback != null) callback.onFinish();
        }
        @Override public void animateCamera(ICameraUpdate update, int duration, ICancelableCallback callback) {
            if (callback != null) callback.onFinish();
        }
        @Override public void moveCamera(ICameraUpdate update) {}
        @Override public float getMaxZoomLevel() { return 18f; }
        @Override public float getMinZoomLevel() { return 2f; }
        @Override public void setMyLocationEnabled(boolean enabled) {}
        @Override public IUISettings getUiSettings() { return uiSettings; }
        @Override public void setOnCameraIdleListener(Runnable callback) {}
        @Override public void setOnCameraMoveStartedListener(OnCameraMoveStartedListener listener) {}
        @Override public CameraPosition getCameraPosition() {
            return new CameraPosition(new LatLng(0, 0), 2f);
        }
        @Override public void setOnMapLoadedCallback(Runnable callback) {
            if (callback != null) callback.run();
        }
        @Override public IProjection getProjection() { return projection; }
        @Override public void setPadding(int left, int top, int right, int bottom) {}
        @Override public void setMapStyle(IMapStyleOptions style) {}
        @Override public IMarker addMarker(IMarkerOptions markerOptions) { return new NoOpMarker(); }
        @Override public void setOnMyLocationChangeListener(Consumer<Location> callback) {}
        @Override public void setOnMarkerClickListener(OnMarkerClickListener listener) {}
        @Override public void setOnCameraMoveListener(Runnable callback) {}
        @Override public ICircle addCircle(ICircleOptions circleOptions) { return new NoOpCircle(); }
    }

    private static final class NoOpMapView implements IMapView {
        private final View view;
        private final IMap map = new NoOpMap();

        NoOpMapView(Context context) {
            this.view = new View(context);
        }

        @Override public View getView() { return view; }
        @Override public void getMapAsync(Consumer<IMap> callback) {
            if (callback != null) callback.accept(map);
        }
        @Override public void onResume() {}
        @Override public void onPause() {}
        @Override public void onCreate(Bundle savedInstance) {}
        @Override public void onDestroy() {}
        @Override public void onLowMemory() {}
        @Override public void setOnDispatchTouchEventInterceptor(ITouchInterceptor touchInterceptor) {}
        @Override public void setOnInterceptTouchEventInterceptor(ITouchInterceptor touchInterceptor) {}
        @Override public void setOnLayoutListener(Runnable callback) {}
    }
}
