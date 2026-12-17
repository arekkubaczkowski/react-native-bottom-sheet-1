import Foundation

@main
struct DismissDragTests {
  static func main() {
    for anchor: CGFloat in [0, 400] {
      var drag = DismissDrag(anchor: anchor, current: anchor, openHeight: 400)
      let short = drag.move(by: 31, minimum: 0) - anchor
      precondition(short > 0 && short < 31)
      precondition(!drag.requestsDismiss(velocity: 1000))
      _ = drag.move(by: 1, minimum: 0)
      precondition(!drag.requestsDismiss(velocity: 599))
      precondition(drag.requestsDismiss(velocity: 600))
      _ = drag.move(by: 48, minimum: 0)
      precondition(drag.requestsDismiss(velocity: 0))
      let far = drag.move(by: 500, minimum: 0) - anchor
      precondition(far > 31 && far <= 32)
      precondition(!drag.requestsDismiss(velocity: -100))
      _ = drag.move(by: -12, minimum: 0)
      precondition(!drag.requestsDismiss(velocity: 0))
    }

    var drag = DismissDrag(anchor: 400, current: 420, openHeight: 400)
    precondition(drag.move(by: -5, minimum: 0) == 415)
    _ = drag.move(by: 70, minimum: 0)
    precondition(!drag.requestsDismiss(velocity: 0))
    precondition(drag.move(by: -100, minimum: 0) == 385)
    precondition(drag.move(by: 15, minimum: 0) == 400)
    precondition(!drag.requestsDismiss(velocity: 1000))
  }
}
