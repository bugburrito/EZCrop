package io.github.bugburrito.ezcrop.core

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InitialFramingTest {

    private val image = IntSize(3000, 2000)

    // Away from the origin and not dividing evenly, so offsets and rounding show.
    private val square = Rect(37f, 311f, 37f + 1003f, 311f + 1003f)
    private val wide = Rect(0f, 120f, 1079f, 120f + 1079f * 9f / 16f)

    private fun minScale(frame: Rect) =
        maxOf(frame.width / image.width, frame.height / image.height)

    private fun framing(area: CropArea?, frame: Rect) =
        computeInitialFraming(area, frame, image, minScale(frame), minScale(frame) * 5)

    private fun areaOf(framing: Framing, frame: Rect) = computeSafeImageCropArea(
        image,
        framing.scale,
        framing.offset,
        CropAreaF(frame.left, frame.top, frame.width, frame.height)
    )

    private fun assertSameArea(expected: CropArea, actual: CropArea) {
        val message = "expected $expected but was $actual"
        assertTrue(message, kotlin.math.abs(expected.left - actual.left) <= 1)
        assertTrue(message, kotlin.math.abs(expected.top - actual.top) <= 1)
        assertTrue(message, kotlin.math.abs(expected.width - actual.width) <= 1)
        assertTrue(message, kotlin.math.abs(expected.height - actual.height) <= 1)
    }

    private fun assertRoundTrip(area: CropArea, frame: Rect) =
        assertSameArea(area, areaOf(framing(area, frame), frame))

    private fun assertFilled(framing: Framing, frame: Rect) {
        val tolerance = 0.01f
        assertTrue(framing.scale >= minScale(frame) && framing.scale <= minScale(frame) * 5)
        assertTrue(framing.offset.x <= frame.left + tolerance)
        assertTrue(framing.offset.y <= frame.top + tolerance)
        assertTrue(framing.offset.x + image.width * framing.scale >= frame.right - tolerance)
        assertTrue(framing.offset.y + image.height * framing.scale >= frame.bottom - tolerance)
    }

    @Test
    fun centeredAreaComesBack() {
        assertRoundTrip(CropArea(1000, 500, 1000, 1000), square)
        assertRoundTrip(CropArea(700, 550, 1600, 900), wide)
    }

    @Test
    fun cornerAreasComeBack() {
        assertRoundTrip(CropArea(0, 0, 700, 700), square)
        assertRoundTrip(CropArea(2300, 1300, 700, 700), square)
        assertRoundTrip(CropArea(1400, 1100, 1600, 900), wide)
    }

    @Test
    fun fullyZoomedAreaComesBack() {
        // The smallest areas EZCrop can report: a fifth of the initial framing, rounded.
        assertRoundTrip(CropArea(1234, 777, 400, 400), square)
        assertRoundTrip(CropArea(2600, 1600, 400, 400), square)
        assertRoundTrip(CropArea(1111, 999, 600, 338), wide)
    }

    @Test
    fun areaSurvivesAnotherFrameSizeOfTheSameShape() {
        val rotated = Rect(600f, 0f, 1100f, 500f)
        assertRoundTrip(CropArea(120, 340, 900, 900), rotated)
    }

    @Test
    fun noAreaOrAnEmptyOneGivesTheCenteredDefault() {
        val scale = minScale(square)
        val default = Framing(
            scale,
            Offset(
                square.center.x - image.width * scale / 2f,
                square.center.y - image.height * scale / 2f
            )
        )
        assertEquals(default, framing(null, square))
        assertEquals(default, framing(CropArea(10, 10, 0, 500), square))
        assertEquals(default, framing(CropArea(10, 10, 500, 0), square))
        assertEquals(default, framing(CropArea(10, 10, -5, -5), square))
    }

    @Test
    fun areasThatDoNotFitStillFillTheFrame() {
        val areas = listOf(
            CropArea(0, 0, 3000, 2000), // another shape than the frame
            CropArea(2800, 0, 200, 2000),
            CropArea(100, 100, 1, 1), // beyond the zoom limit
            CropArea(-500, -500, 9000, 9000),
            CropArea(5000, 4000, 700, 700), // outside the image
            CropArea(-5000, -4000, 700, 700),
        )
        for (frame in listOf(square, wide)) {
            for (area in areas) assertFilled(framing(area, frame), frame)
        }
    }

    @Test
    fun frameWithoutSizeDoesNotCrash() {
        val empty = Rect(0f, 0f, 0f, 0f)
        assertEquals(0f, framing(CropArea(0, 0, 100, 100), empty).scale)
    }
}
