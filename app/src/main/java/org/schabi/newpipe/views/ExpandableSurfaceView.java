package org.schabi.newpipe.views;

import android.content.Context;
import android.util.AttributeSet;
import android.view.SurfaceView;
import android.view.View;

import com.google.android.exoplayer2.ui.AspectRatioFrameLayout;

import org.schabi.newpipe.player.helper.VideoZoomState;

import static com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT;
import static com.google.android.exoplayer2.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM;

public class ExpandableSurfaceView extends SurfaceView {
    private int resizeMode = RESIZE_MODE_FIT;
    private int baseHeight = 0;
    private int maxHeight = 0;
    private float videoAspectRatio = 0.0f;
    private float scaleX = 1.0f;
    private float scaleY = 1.0f;
    private final VideoZoomState zoomState = new VideoZoomState();

    public ExpandableSurfaceView(final Context context, final AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(final int widthMeasureSpec, final int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        if (videoAspectRatio == 0.0f) {
            return;
        }

        int width = MeasureSpec.getSize(widthMeasureSpec);
        final boolean verticalVideo = videoAspectRatio < 1;
        // Use maxHeight only on non-fit resize mode and in vertical videos
        int height = maxHeight != 0
                && resizeMode != RESIZE_MODE_FIT
                && verticalVideo ? maxHeight : baseHeight;

        if (width == 0 || height == 0) {
            return;
        }

        final float viewAspectRatio = width / ((float) height);
        final float aspectDeformation = (videoAspectRatio / viewAspectRatio) - 1;
        scaleX = 1.0f;
        scaleY = 1.0f;

        if (resizeMode == RESIZE_MODE_FIT) {
            if (aspectDeformation > 0) {
                height = (int) (width / videoAspectRatio);
            } else {
                width = (int) (height * videoAspectRatio);
            }
        } else if (resizeMode == RESIZE_MODE_ZOOM) {
            if (aspectDeformation < 0) {
                scaleY = viewAspectRatio / videoAspectRatio;
            } else {
                scaleX = videoAspectRatio / viewAspectRatio;
            }
        }

        super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }

    /**
     * Scale view only in {@link #onLayout} to make transition for ZOOM mode as smooth as possible.
     */
    @Override
    protected void onLayout(final boolean changed,
                            final int left, final int top, final int right, final int bottom) {
        final View parent = (View) getParent();
        if (parent != null) {
            zoomState.clamp(getContentWidth(), getContentHeight(),
                    parent.getWidth(), parent.getHeight());
        }
        applyTransform();
    }

    private void applyTransform() {
        setScaleX(scaleX * zoomState.getZoom());
        setScaleY(scaleY * zoomState.getZoom());
        setTranslationX(zoomState.getTranslationX());
        setTranslationY(zoomState.getTranslationY());
    }

    /** @return the width of the video on screen at zoom 1, i.e. with only resize mode applied */
    private float getContentWidth() {
        return getWidth() * scaleX;
    }

    /** @return the height of the video on screen at zoom 1, i.e. with only resize mode applied */
    private float getContentHeight() {
        return getHeight() * scaleY;
    }

    /*//////////////////////////////////////////////////////////////////////////
    // Pinch to zoom
    //////////////////////////////////////////////////////////////////////////*/

    /**
     * Zooms the video by {@code factor} around the focus point.
     *
     * @param factor scale factor to multiply the current zoom by
     * @param focusX x coordinate of the focus point, in the parent's coordinate system
     * @param focusY y coordinate of the focus point, in the parent's coordinate system
     */
    public void zoomBy(final float factor, final float focusX, final float focusY) {
        final View parent = (View) getParent();
        if (parent == null) {
            return;
        }
        zoomState.zoomBy(factor,
                focusX - (getLeft() + getRight()) / 2.0f,
                focusY - (getTop() + getBottom()) / 2.0f,
                getContentWidth(), getContentHeight(), parent.getWidth(), parent.getHeight());
        applyTransform();
    }

    /**
     * Moves the zoomed video by the given amount of pixels, within the video's bounds.
     *
     * @param dx horizontal distance in pixels
     * @param dy vertical distance in pixels
     */
    public void panBy(final float dx, final float dy) {
        final View parent = (View) getParent();
        if (parent == null) {
            return;
        }
        zoomState.panBy(dx, dy,
                getContentWidth(), getContentHeight(), parent.getWidth(), parent.getHeight());
        applyTransform();
    }

    public boolean isZoomed() {
        return zoomState.isZoomed();
    }

    public void resetZoom() {
        if (!zoomState.isZoomed()) {
            return;
        }
        zoomState.reset();
        applyTransform();
    }

    /**
     * @param base The height that will be used in every resize mode as a minimum height
     * @param max  The max height for vertical videos in non-FIT resize modes
     */
    public void setHeights(final int base, final int max) {
        if (baseHeight == base && maxHeight == max) {
            return;
        }
        baseHeight = base;
        maxHeight = max;
        requestLayout();
    }

    public void setResizeMode(@AspectRatioFrameLayout.ResizeMode final int newResizeMode) {
        if (resizeMode == newResizeMode) {
            return;
        }

        resizeMode = newResizeMode;
        zoomState.reset();
        requestLayout();
    }

    @AspectRatioFrameLayout.ResizeMode
    public int getResizeMode() {
        return resizeMode;
    }

    public void setAspectRatio(final float aspectRatio) {
        if (videoAspectRatio == aspectRatio || aspectRatio == 0 || !Float.isFinite(aspectRatio)) {
            return;
        }

        videoAspectRatio = aspectRatio;
        zoomState.reset();
        requestLayout();
    }
}
