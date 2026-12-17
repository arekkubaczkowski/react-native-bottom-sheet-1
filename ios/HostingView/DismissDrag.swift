import Foundation

/// Only movement below the lowest reachable open detent counts toward dismissal.
struct DismissDrag {
  let anchor: CGFloat
  private(set) var rawY: CGFloat
  private var peak: CGFloat = 0
  private let limit: CGFloat
  private var residual: CGFloat
  var pull: CGFloat { max(0, rawY - anchor) }

  init(anchor: CGFloat, current: CGFloat, openHeight: CGFloat) {
    self.anchor = anchor
    rawY = min(current, anchor)
    limit = min(32, openHeight / 2)
    // An opening spring can be farther from the anchor than the entire resistance range.
    residual = max(0, current - anchor)
  }

  mutating func move(by delta: CGFloat, minimum: CGFloat) -> CGFloat {
    let next = rawY + delta
    if next <= anchor {
      peak = 0
      rawY = max(minimum, min(anchor, next + residual))
      residual = max(0, next + residual - anchor)
      return rawY + residual
    }
    rawY = next
    peak = max(peak, pull)
    return anchor + residual + max(0, limit - residual) * (1 - exp(-pull / 80))
  }

  func requestsDismiss(velocity: CGFloat) -> Bool {
    velocity > -100 && peak - pull < 12 && (pull >= 80 || (pull >= 32 && velocity >= 600))
  }
}
