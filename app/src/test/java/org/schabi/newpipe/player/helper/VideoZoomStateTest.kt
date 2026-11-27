package org.schabi.newpipe.player.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoZoomStateTest {
    private val state = VideoZoomState()

    private fun zoom(factor: Float, focusX: Float = 0f, focusY: Float = 0f) = state.zoomBy(factor, focusX, focusY, W, H, W, H)

    private fun pan(dx: Float, dy: Float) = state.panBy(dx, dy, W, H, W, H)

    @Test
    fun `initial state is not zoomed`() {
        assertEquals(1f, state.zoom, DELTA)
        assertFalse(state.isZoomed)
        assertEquals(0f, state.translationX, DELTA)
        assertEquals(0f, state.translationY, DELTA)
    }

    @Test
    fun `zoom is clamped between min and max`() {
        zoom(0.5f)
        assertEquals(VideoZoomState.MIN_ZOOM, state.zoom, DELTA)
        zoom(100f)
        assertEquals(VideoZoomState.MAX_ZOOM, state.zoom, DELTA)
        assertTrue(state.isZoomed)
    }

    @Test
    fun `invalid factors are ignored`() {
        zoom(2f)
        zoom(Float.NaN)
        zoom(0f)
        zoom(-1f)
        zoom(Float.POSITIVE_INFINITY)
        assertEquals(2f, state.zoom, DELTA)
    }

    @Test
    fun `zooming at centre does not translate`() {
        zoom(2f)
        assertEquals(0f, state.translationX, DELTA)
        assertEquals(0f, state.translationY, DELTA)
    }

    @Test
    fun `zooming keeps focus point fixed`() {
        // point at (200, 100) relative to centre should stay under the fingers
        zoom(2f, 200f, 100f)
        // content point p = (200, 100) maps to t + zoom * p, which must equal the focus
        assertEquals(200f, state.translationX + 2f * 200f, DELTA)
        assertEquals(100f, state.translationY + 2f * 100f, DELTA)
    }

    @Test
    fun `pan is limited to content edges`() {
        zoom(2f)
        pan(10_000f, -10_000f)
        // content is 2x container: may move by half the extra size on each axis
        assertEquals((W * 2 - W) / 2, state.translationX, DELTA)
        assertEquals(-(H * 2 - H) / 2, state.translationY, DELTA)
    }

    @Test
    fun `pan is not possible when not zoomed`() {
        pan(50f, 50f)
        assertEquals(0f, state.translationX, DELTA)
        assertEquals(0f, state.translationY, DELTA)
    }

    @Test
    fun `content smaller than container stays centred on that axis`() {
        // letterboxed video: content fills the width but only half the height
        state.zoomBy(1.5f, 0f, 0f, W, H / 2, W, H)
        state.panBy(100f, 100f, W, H / 2, W, H)
        assertEquals(100f, state.translationX, DELTA)
        assertEquals(0f, state.translationY, DELTA)
    }

    @Test
    fun `zooming out re-clamps translation`() {
        zoom(4f)
        pan(10_000f, 10_000f)
        zoom(0.25f)
        assertEquals(0f, state.translationX, DELTA)
        assertEquals(0f, state.translationY, DELTA)
    }

    @Test
    fun `reset restores initial state`() {
        zoom(3f, 100f, 100f)
        state.reset()
        assertEquals(1f, state.zoom, DELTA)
        assertFalse(state.isZoomed)
        assertEquals(0f, state.translationX, DELTA)
        assertEquals(0f, state.translationY, DELTA)
    }

    companion object {
        private const val W = 1920f
        private const val H = 1080f
        private const val DELTA = 0.001f
    }
}
