import UIKit

private final class Pan: UIPanGestureRecognizer {
  var phase: UIGestureRecognizer.State = .began
  var dy: CGFloat = 0
  var speed: CGFloat = 0

  override var state: UIGestureRecognizer.State {
    get { phase }
    set { phase = newValue }
  }

  override func translation(in view: UIView?) -> CGPoint { CGPoint(x: 0, y: dy) }
  override func velocity(in view: UIView?) -> CGPoint { CGPoint(x: 0, y: speed) }
}

private final class Listener: NSObject, BottomSheetHostingViewDelegate {
  var attempts = 0
  func bottomSheetHostingViewDidRequestClose(_ view: BottomSheetHostingView) { attempts += 1 }
  func bottomSheetHostingView(_ view: BottomSheetHostingView, didChangeIndex index: Int) {}
  func bottomSheetHostingView(_ view: BottomSheetHostingView, didSettle index: Int) {}
  func bottomSheetHostingView(
    _ view: BottomSheetHostingView, didChangePosition position: CGFloat, index: CGFloat
  ) {}
  func bottomSheetHostingView(_ view: BottomSheetHostingView, didReportError message: String) {}
  func bottomSheetHostingViewDidLayout(_ view: BottomSheetHostingView) {}
  func bottomSheetHostingViewDidUpdateScrim(_ view: BottomSheetHostingView) {}
}

@main
struct BottomSheetHostDismissTests {
  @MainActor static func main() {
    func check(
      _ positions: [CGFloat], firstProgrammatic: Bool = false, initialHeight: CGFloat? = nil,
      pull: CGFloat, speed: CGFloat = 0, cancelled: Bool = false, attempts: Int
    ) {
      let host = BottomSheetHostingView(frame: CGRect(x: 0, y: 0, width: 400, height: 800))
      host.sheetContainer.frame = host.bounds
      host.detentSpecs = positions.enumerated().map { index, height in
        DetentSpec(position: height, programmatic: firstProgrammatic && index == 0, insets: .init())
      }
      let start = positions.count - 1
      host.targetIndex = start
      host.hasCloseRequestHandler = true
      let listener = Listener()
      host.eventDelegate = listener
      let height = initialHeight ?? positions[start]
      host.setSheetTranslation(800 - positions[start])
      if initialHeight != nil {
        host.activeSpring = CriticalSpring(
          from: 800 - height, target: 800 - positions[start], v0: 0, omega: 1,
          startTime: CACurrentMediaTime() + 10, duration: 8
        )
      }
      let pan = Pan()
      host.handlePan(pan)
      pan.phase = .changed
      pan.dy = pull
      host.handlePan(pan)
      let visible = host.currentSheetHeight
      precondition(visible > 0 && visible <= height && visible >= height - pull)
      pan.phase = cancelled ? .cancelled : .ended
      pan.speed = speed
      host.handlePan(pan)
      precondition(host.pendingSnapRequest?.index == start)
      precondition(host.pendingSnapRequest?.emitIndexChange == false)
      precondition(listener.attempts == attempts)
    }

    let host = BottomSheetHostingView(frame: CGRect(x: 0, y: 0, width: 400, height: 800))
    host.sheetContainer.frame = host.bounds
    host.detentSpecs = [0, 400].map { DetentSpec(position: $0, programmatic: false, insets: .init()) }
    host.targetIndex = 1
    host.hasCloseRequestHandler = true
    host.setSheetTranslation(400)
    let pan = Pan()
    host.handlePan(pan)
    pan.phase = .changed
    pan.dy = -160
    host.handlePan(pan)
    let lift = host.currentSheetHeight - 400
    pan.dy = 320
    host.handlePan(pan)
    let drop = 400 - host.currentSheetHeight
    precondition(lift > 0 && abs(lift - drop) < 0.01, "Asymmetric resistance: \(lift), \(drop)")
    pan.dy = -160
    host.handlePan(pan)
    precondition(abs(host.currentSheetHeight - 400) < 0.01)

    pan.dy = 80
    host.handlePan(pan)
    let offset = 400 - host.currentSheetHeight
    pan.phase = .ended
    pan.speed = 700
    host.handlePan(pan)
    guard let request = host.pendingSnapRequest else { fatalError("Missing return spring") }
    precondition(abs(request.velocity - pan.speed * rubberBandSlope(offset, limit: overdragLimit)) < 0.01)

    check([0, 0, 400], firstProgrammatic: true, pull: 260, attempts: 1)
    check([0, 0, 400, 800], pull: 400, speed: 900, attempts: 0)
    check([0, 400], initialHeight: 150, pull: 1, attempts: 0)
    check([0, 400], initialHeight: 380, pull: 60, attempts: 0)
    check([0, 20], pull: 90, attempts: 1)
    check([0, 400], pull: 120, cancelled: true, attempts: 0)
  }
}
