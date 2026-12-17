package com.swmansion.reactnativebottomsheet.host

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/** Only movement below the lowest reachable open detent counts toward dismissal. */
internal class DismissDrag(
  private val anchor: Float,
  current: Float,
  private val density: Float,
  openHeight: Float,
) {
  private var rawY = min(current, anchor)
  private var peak = 0f
  private val limit = min(32f * density, openHeight / 2f)
  // An opening spring can be farther from the anchor than the entire resistance range.
  private var residual = max(0f, current - anchor)
  val inputY: Float get() = rawY + residual
  val distanceToAnchor: Float get() = max(0f, inputY - anchor)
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
    return anchor + residual + max(0f, limit - residual) * (1f - exp(-pull / 80f))
  }

  fun requestsDismiss(velocity: Float): Boolean =
    velocity > -100f * density && peak - pull < 12f &&
      (pull >= 80f || (pull >= 32f && velocity >= 600f * density))
}
