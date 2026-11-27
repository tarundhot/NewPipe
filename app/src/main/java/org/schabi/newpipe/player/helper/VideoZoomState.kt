package org.schabi.newpipe.player.helper

import kotlin.math.max

/**
 * Holds the user-controlled zoom level and pan offset of the video surface, and contains the
 * math needed for pinch-to-zoom.
 *
 * All coordinates are relative to the centre of the container, and the content is assumed to be
 * centred inside the container when it is not translated. The content is never allowed to be
 * panned so far that the container shows black bars on a side where the content could cover it.
 */
class VideoZoomState(
    private val minZoom: Float = MIN_ZOOM,
    private val maxZoom: Float = MAX_ZOOM
) {
    var zoom = minZoom
        private set
    var translationX = 0f
        private set
    var translationY = 0f
        private set

    val isZoomed: Boolean
        get() = zoom > minZoom

    /**
     * Multiplies the current zoom by [factor], keeping the content point under the focus
     * ([focusX], [focusY]) in the same place on screen.
     *
     * @param contentWidth  width of the content at zoom 1, in container pixels
     * @param contentHeight height of the content at zoom 1, in container pixels
     */
    fun zoomBy(
        factor: Float,
        focusX: Float,
        focusY: Float,
        contentWidth: Float,
        contentHeight: Float,
        containerWidth: Float,
        containerHeight: Float
    ) {
        if (!factor.isFinite() || factor <= 0f) {
            return
        }
        val newZoom = (zoom * factor).coerceIn(minZoom, maxZoom)
        val ratio = newZoom / zoom
        translationX = focusX - ratio * (focusX - translationX)
        translationY = focusY - ratio * (focusY - translationY)
        zoom = newZoom
        clamp(contentWidth, contentHeight, containerWidth, containerHeight)
    }

    fun panBy(
        dx: Float,
        dy: Float,
        contentWidth: Float,
        contentHeight: Float,
        containerWidth: Float,
        containerHeight: Float
    ) {
        translationX += dx
        translationY += dy
        clamp(contentWidth, contentHeight, containerWidth, containerHeight)
    }

    /**
     * Restricts the translation so that the zoomed content never leaves uncovered space inside
     * the container on an axis where the content is larger than the container. On an axis where
     * the content fits, it stays centred.
     */
    fun clamp(
        contentWidth: Float,
        contentHeight: Float,
        containerWidth: Float,
        containerHeight: Float
    ) {
        val maxX = max(0f, (contentWidth * zoom - containerWidth) / 2f)
        val maxY = max(0f, (contentHeight * zoom - containerHeight) / 2f)
        translationX = translationX.coerceIn(-maxX, maxX)
        translationY = translationY.coerceIn(-maxY, maxY)
    }

    fun reset() {
        zoom = minZoom
        translationX = 0f
        translationY = 0f
    }

    companion object {
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 4f
    }
}
