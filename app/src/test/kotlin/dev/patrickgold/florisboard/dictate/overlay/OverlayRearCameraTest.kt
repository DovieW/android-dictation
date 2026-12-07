package dev.patrickgold.florisboard.dictate.overlay

import android.hardware.camera2.CaptureResult
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OverlayRearCameraTest {
    @Test
    fun `an autofocus camera waits while the lens scans`() {
        val exposure = CaptureResult.CONTROL_AE_STATE_CONVERGED
        assertFalse(OverlayRearCamera.meteringSettled(true, CaptureResult.CONTROL_AF_STATE_INACTIVE, exposure))
        assertFalse(OverlayRearCamera.meteringSettled(true, CaptureResult.CONTROL_AF_STATE_ACTIVE_SCAN, exposure))
        assertTrue(OverlayRearCamera.meteringSettled(true, CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED, exposure))
    }

    @Test
    fun `focus lock waits for exposure and accepts a low light result`() {
        val focus = CaptureResult.CONTROL_AF_STATE_FOCUSED_LOCKED
        assertFalse(OverlayRearCamera.meteringSettled(true, focus, CaptureResult.CONTROL_AE_STATE_SEARCHING))
        assertTrue(OverlayRearCamera.meteringSettled(true, focus, CaptureResult.CONTROL_AE_STATE_FLASH_REQUIRED))
    }

    @Test
    fun `fixed-focus cameras can capture when exposure has settled or is unavailable`() {
        assertFalse(OverlayRearCamera.meteringSettled(false, null, CaptureResult.CONTROL_AE_STATE_SEARCHING))
        assertTrue(OverlayRearCamera.meteringSettled(false, null, CaptureResult.CONTROL_AE_STATE_CONVERGED))
        assertTrue(OverlayRearCamera.meteringSettled(false, null, null))
    }
}
