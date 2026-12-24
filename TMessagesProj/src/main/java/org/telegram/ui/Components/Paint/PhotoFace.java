package org.telegram.ui.Components.Paint;

import android.graphics.Bitmap;
import android.graphics.PointF;

import org.telegram.ui.Components.Size;

/**
 * No-op PhotoFace placeholder replacing GMS Vision face landmarks in balGram Pure.
 */
public class PhotoFace {
    private float width;
    private float angle;
    private PointF foreheadPoint;
    private PointF eyesCenterPoint;
    private float eyesDistance;
    private PointF mouthPoint;
    private PointF chinPoint;

    public PhotoFace(Object face, Bitmap sourceBitmap, Size targetSize, boolean sideward) {
    }

    public boolean isSufficient() {
        return false;
    }

    public PointF getPointForAnchor(int anchor) {
        return null;
    }

    public float getWidthForAnchor(int anchor) {
        return width;
    }

    public float getAngle() {
        return angle;
    }
}
