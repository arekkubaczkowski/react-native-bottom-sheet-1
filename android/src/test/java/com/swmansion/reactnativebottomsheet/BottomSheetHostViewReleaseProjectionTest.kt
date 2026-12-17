package com.swmansion.reactnativebottomsheet

import android.app.Activity
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.facebook.react.internal.featureflags.ReactNativeFeatureFlagsForTests
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val WIDTH_PX = 1080
private const val HEIGHT_PX = 1920
private const val TOUCH_STEP_MS = 16L

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], shadows = [TestArgumentsShadow::class])
class BottomSheetHostViewReleaseProjectionTest {
  @Before
  fun useLocalReactNativeFeatureFlags() {
    ReactNativeFeatureFlagsForTests.setUp()
  }

  @Test
  fun `a gentle release short of the midpoint reaches the detent it was heading for`() {
    withSheet(listOf(0.0, 300.0, 600.0)) { sheet, listener ->
      sheet.drag(-120f to 240L)

      assertEquals(listOf(2), listener.indexChanges)
    }
  }

  @Test
  fun `a drag that stops before release still resolves on where it stopped`() {
    withSheet(listOf(0.0, 300.0, 600.0)) { sheet, listener ->
      sheet.drag(-120f to 240L, 0f to 300L)

      assertEquals(listOf(1), listener.indexChanges)
    }
  }

  @Test
  fun `a draggable zero after a programmatic zero still needs confirmation`() {
    withSheet(listOf(0.0, 0.0, 400.0), start = 2, firstProgrammatic = true) { sheet, listener ->
      sheet.hasCloseRequestHandler = true
      sheet.drag(260f * sheet.resources.displayMetrics.density to 320L)
      assertEquals(emptyList<Int>(), listener.indexChanges)
      assertEquals(1, listener.requests)
    }
  }

  @Test
  fun `reversing a nested pull unwinds resistance even when expansion belongs to the child`() {
    for (expand in listOf(0, 1)) {
      withSheet(listOf(0.0, 300.0, 600.0)) { sheet, listener ->
        sheet.nestedPull(expand, reverse = 60, velocity = 0f)
        assertEquals(0, listener.requests)
        assertEquals(emptyList<Int>(), listener.indexChanges)
      }
    }
  }

  @Test
  fun `a fling back into the list cancels the attempt before nested stop`() {
    withSheet(listOf(0.0, 300.0, 600.0)) { sheet, listener ->
      sheet.nestedPull(expand = 1, reverse = 0, velocity = 800f)
      assertEquals(0, listener.requests)
      assertEquals(emptyList<Int>(), listener.indexChanges)
    }
  }

  @Test
  fun `nested stop and pre-fling report a deliberate pull only once`() {
    for (velocity in listOf(0f, -800f)) {
      withSheet(listOf(0.0, 300.0, 600.0)) { sheet, listener ->
        sheet.nestedPull(expand = 1, reverse = 0, velocity = velocity)
        assertEquals(1, listener.requests)
        assertEquals(emptyList<Int>(), listener.indexChanges)
      }
    }
  }

  private fun BottomSheetHostView.nestedPull(expand: Int, reverse: Int, velocity: Float) {
    scrollCollapseCoordination = 2
    scrollExpandCoordination = expand
    hasCloseRequestHandler = true
    val child = requireNotNull(getSheetChildAt(0))
    val type = ViewCompat.TYPE_TOUCH
    val density = resources.displayMetrics.density
    val x = WIDTH_PX / 2f
    val y = HEIGHT_PX - 100f * density
    child.isClickable = true
    dispatch(1000L, 1000L, MotionEvent.ACTION_DOWN, x, y)
    onNestedScrollAccepted(child, child, ViewCompat.SCROLL_AXIS_VERTICAL, type)
    onNestedPreScroll(child, 0, (-100 * density).toInt(), IntArray(2), type)
    if (reverse > 0) {
      val consumed = IntArray(2)
      val dy = (reverse * density).toInt()
      onNestedPreScroll(child, 0, dy, consumed, type)
      assertEquals(dy, consumed[1])
    }
    if (velocity != 0f) {
      val intercepted = onNestedPreFling(child, 0f, velocity * density)
      if (velocity > 0) assertFalse(intercepted)
    }
    dispatch(1000L, 1300L, MotionEvent.ACTION_UP, x, y)
    onStopNestedScroll(child, type)
  }

  // Presses 100dp above the bottom edge, then moves through (distance px, duration ms) segments
  // and lifts where the last one ends.
  private fun BottomSheetHostView.drag(vararg segments: Pair<Float, Long>) {
    val x = WIDTH_PX / 2f
    var y = HEIGHT_PX - 100f * resources.displayMetrics.density
    val downTime = 1_000L
    var time = downTime
    dispatch(downTime, time, MotionEvent.ACTION_DOWN, x, y)
    for ((distance, duration) in segments) {
      val steps = (duration / TOUCH_STEP_MS).toInt()
      repeat(steps) {
        y += distance / steps
        time += TOUCH_STEP_MS
        dispatch(downTime, time, MotionEvent.ACTION_MOVE, x, y)
      }
    }
    dispatch(downTime, time + TOUCH_STEP_MS, MotionEvent.ACTION_UP, x, y)
  }

  private fun BottomSheetHostView.dispatch(
    downTime: Long,
    time: Long,
    action: Int,
    x: Float,
    y: Float,
  ) {
    val event = MotionEvent.obtain(downTime, time, action, x, y, 0)
    try {
      dispatchTouchEvent(event)
    } finally {
      event.recycle()
    }
  }

  private fun withSheet(
    detents: List<Double>,
    start: Int = 1,
    firstProgrammatic: Boolean = false,
    block: (BottomSheetHostView, RecordingListener) -> Unit,
  ) {
    val controller = Robolectric.buildActivity(Activity::class.java).setup()
    val activity = controller.get()
    val sheet = BottomSheetHostView(activity)
    val listener = RecordingListener()
    try {
      sheet.animateIn = false
      sheet.setDetents(
        detents.mapIndexed { index, value ->
          mapOf(
            "value" to value,
            "kind" to "points",
            "programmatic" to (firstProgrammatic && index == 0),
          )
        },
      )
      sheet.setIndex(start)
      val content = FrameLayout(activity)
      sheet.addSheetChild(content, 0)
      activity.setContentView(sheet, ViewGroup.LayoutParams(WIDTH_PX, HEIGHT_PX))
      layout(sheet, content)
      sheet.listener = listener
      listener.clear()
      block(sheet, listener)
    } finally {
      sheet.destroy()
      // Drain the cancelled spring's frame before Robolectric resets the looper, or a later test's
      // spring can wait forever for the discarded callback.
      shadowOf(Looper.getMainLooper()).idle()
      controller.close()
    }
  }

  private fun layout(sheet: BottomSheetHostView, content: FrameLayout) {
    content.measure(
      View.MeasureSpec.makeMeasureSpec(WIDTH_PX, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(HEIGHT_PX, View.MeasureSpec.EXACTLY),
    )
    sheet.measure(
      View.MeasureSpec.makeMeasureSpec(WIDTH_PX, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(HEIGHT_PX, View.MeasureSpec.EXACTLY),
    )
    sheet.layout(0, 0, WIDTH_PX, HEIGHT_PX)
    shadowOf(Looper.getMainLooper()).idle()
  }
}

private class RecordingListener : BottomSheetViewListener {
  val indexChanges = mutableListOf<Int>()
  var requests = 0

  fun clear() {
    indexChanges.clear()
    requests = 0
  }

  override fun onIndexChange(index: Int) {
    indexChanges.add(index)
  }

  override fun onSettle(index: Int) = Unit

  override fun onPositionChange(position: Double, index: Double) = Unit

  override fun onCloseRequest() {
    requests++
  }
}
