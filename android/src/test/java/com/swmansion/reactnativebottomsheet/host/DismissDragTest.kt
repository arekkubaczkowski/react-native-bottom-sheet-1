package com.swmansion.reactnativebottomsheet.host

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DismissDragTest {
  @Test
  fun `distance and velocity use finger travel in dp at any density`() {
    for (density in listOf(1f, 2f, 3f, 3.5f)) {
      val anchor = 400f * density
      val drag = DismissDrag(anchor, anchor, density)
      val short = drag.move(31f * density, 0f) - anchor
      assertTrue(short > 0 && short < 31f * density)
      assertFalse(drag.requestsDismiss(1000f * density))
      drag.move(density, 0f)
      assertFalse(drag.requestsDismiss(599f * density))
      assertTrue(drag.requestsDismiss(600f * density))
      drag.move(48f * density, 0f)
      assertTrue(drag.requestsDismiss(0f))
      val far = (drag.move(500f * density, 0f) - anchor) / density
      assertTrue(far > 31f && far <= 32f)
      assertFalse(drag.requestsDismiss(-100f * density))
      drag.move(-12f * density, 0f)
      assertFalse(drag.requestsDismiss(0f))
    }
  }

  @Test
  fun `catching the spring accounts for nested scroll without inheriting dismissal distance`() {
    val drag = DismissDrag(anchor = 400f, current = 420f, density = 1f)
    assertEquals(415f, drag.move(-5f, 0f), 0f)
    drag.move(70f, 0f)
    assertEquals(485f, drag.inputY, 0f)
    assertFalse(drag.requestsDismiss(0f))
    assertEquals(385f, drag.move(-100f, 0f), 0f)
    assertEquals(400f, drag.move(15f, 0f), 0f)
    assertFalse(drag.requestsDismiss(1000f))
  }
}
