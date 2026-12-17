"use strict";

/// <reference lib="dom" />

export const readSafeAreaTop = (() => {
  let probe = null;
  return () => {
    if (probe === null) {
      probe = document.createElement('div');
      probe.style.cssText = 'position:fixed;top:0;left:0;width:0;height:0;visibility:hidden;pointer-events:none;padding-top:env(safe-area-inset-top);';
      document.body.appendChild(probe);
    }
    const value = parseFloat(getComputedStyle(probe).paddingTop);
    return Number.isFinite(value) ? value : 0;
  };
})();

// UIScrollView's rubber band: the share of the drag the sheet follows at first.
const RUBBER_BAND_COEFFICIENT = 0.55;

// How far past its largest detent the sheet can lift, as
// UISheetPresentationController measured on iOS 26.5, whatever the room above
// the detent.
export const OVERDRAG_LIMIT = 110;

// How far a drag `over` the sheet's largest detent moves it: UIScrollView's
// rubber band, which approaches `limit`. Pass at most the room above the
// detent, so the sheet never lifts off the bottom edge.
export const rubberBand = (over, limit) => limit > 0 ? (1 - 1 / (over * RUBBER_BAND_COEFFICIENT / limit + 1)) * limit : 0;

// The un-banded drag distance that produces `lift` under `rubberBand`.
export const inverseRubberBand = (lift, limit) => {
  if (lift <= 0 || limit <= 0) return 0;
  const clamped = Math.min(lift, limit * 0.999);
  return clamped * limit / (RUBBER_BAND_COEFFICIENT * (limit - clamped));
};

// Derivative of `rubberBand` at a given `lift`: scales pointer velocity to the
// sheet's on-screen velocity while overdragged.
export const rubberBandSlope = (lift, limit) => {
  if (limit <= 0) return 0;
  const remaining = Math.max(0, 1 - lift / limit);
  return RUBBER_BAND_COEFFICIENT * remaining * remaining;
};

// Presses on a scrollbar drag it rather than the sheet.
export const isScrollbarHit = event => {
  const target = event.target;
  if (!(target instanceof HTMLElement)) return false;
  const hasVerticalScrollbar = target.offsetWidth > target.clientWidth;
  const hasHorizontalScrollbar = target.offsetHeight > target.clientHeight;
  return hasVerticalScrollbar && event.offsetX > target.clientWidth || hasHorizontalScrollbar && event.offsetY > target.clientHeight;
};
export const isTextEditingTarget = target => target instanceof HTMLElement && (target.isContentEditable || target.tagName === 'INPUT' || target.tagName === 'TEXTAREA' || target.tagName === 'SELECT');
export const clamp = (value, min, max) => Math.min(Math.max(value, min), max);

/**
 * Formats a color for CSS. Platform color objects have no web equivalent and
 * draw transparent.
 */
export const processedColorToCss = color => {
  if (typeof color === 'string') return color;
  if (typeof color !== 'number') return 'transparent';
  // Processed colors may arrive as signed 32-bit integers.
  const argb = (color % 2 ** 32 + 2 ** 32) % 2 ** 32;
  const channel = shift => Math.floor(argb / 2 ** shift) % 256;
  return `rgba(${channel(16)}, ${channel(8)}, ${channel(0)}, ${channel(24) / 255})`;
};
//# sourceMappingURL=dom.js.map