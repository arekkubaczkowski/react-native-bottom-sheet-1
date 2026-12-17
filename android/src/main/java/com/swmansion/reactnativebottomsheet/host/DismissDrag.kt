package com.swmansion.reactnativebottomsheet.host

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/** Only movement below the lowest reachable open detent counts toward dismissal. */
internal class DismissDrag(private val anchor: Float, current: Float, private val density: Float) {
  private var rawY = min(current, anchor)
  private var peak = 0f
  // Catching the return spring must not count as travel on the new gesture.
  private var residual = (current - anchor).coerceIn(0f, 32f * density)
  val inputY: Float get() = rawY + residual
  val pull: Float get() = max(0f, rawY - anchor) / density

  fun move(delta: Float, minimum: Float): Float {
    val next = rawY + delta
    if (next <= anchor) {
      peak = 0f
      rawY = max(minimum, min(anchor, next + residual))
      residual = max(0f, next + residual - anchor)
      return rawY + residual
    }
    rawY = next
    peak = max(peak, pull)
    return anchor + residual + (32f * density - residual) * (1f - exp(-pull / 80f))
  }

  fun requestsDismiss(velocity: Float): Boolean =
    velocity > -100f * density && peak - pull < 12f &&
      (pull >= 80f || (pull >= 32f && velocity >= 600f * density))
}
