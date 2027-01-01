# Demo: abnormally small fonts — findings

Status: **not addressed yet** (deferred).

## Summary

Running `src/test/java/io/github/parubok/text/multiline/demo/Demo.java` on a HiDPI
laptop makes its fonts look abnormally small. **This is not a bug in `Demo.java`
or the `multiline-label` library — it is a missing HiDPI/fractional-scaling
support in Swing/Java2D on this display setup.**

## Root cause

- The machine's only connected monitor is the **1920×1080 laptop eDP panel**
  (`/sys/class/drm/card1-eDP-1: connected 1920x1080`; DP-1/DP-2 disconnected).
- GNOME/Wayland drives it at **160% fractional scale**: the X11 screen exposed
  via Xwayland is **3072×1728 = exactly 1.6 × 1920×1080**.
- Swing/Java2D over X11 has **no HiDPI awareness**: it renders 1:1 at a fixed
  96 DPI in physical pixels, unaware of the compositor's 1.6× scale.
- Result: a 12 pt font is 16 physical px, while GNOME's own UI text is
  ~13 pt × 1.6 ≈ 27 px tall. Swing text ends up ~0.6× the size of the
  surrounding desktop UI → "abnormally small". Any Swing app would look the
  same on this setup.

## What was verified (it is *not* a code bug)

1. `Demo.createLabel()` sets the label font to the L&F default derived at
   12.0 pt:

   ```java
   var newLabelFont = new MultilineLabel().getFont();   // L&F "Label.font"
   newLabel.setFont(font.deriveFont(12.0f));
   ```

   On this machine (Metal L&F) that resolves to **Dialog bold 12 — the exact
   same font the ordinary `JLabel`s in the control panel use**.

2. A plain `JLabel` and a `MultilineLabel` with that font were rendered side
   by side offscreen: identical `FontMetrics` (ascent=13, descent=4,
   height=17) and pixel-identical glyph sizes. Within the demo window the
   label text is not smaller than any other text.

3. The library's paint path (`MultilineLabelUI.paint` → `g.setFont(...)`)
   performs no scaling.

4. The reference screenshot in `docs/images/demo.png` (taken on a 96-dpi
   Windows machine) shows normal, matching font sizes.

5. `-Dsun.java2d.uiScale` does not help on JDK 27:
   - `1.6` is not honored at all;
   - `2.0` only rescales the coordinate space (screen 3072×1728 → 1536×864)
     and does **not** scale explicitly created fonts (`FontMetrics` stayed
     13/4/17).

## Possible workarounds / future directions

1. GNOME → Settings → Displays → Scale: 100% (or 200%) — Swing text matches
   the desktop again.
2. Compensate manually: in the demo, set **Font Size ≈ 19** (12 × 1.6).
3. General: on HiDPI displays, Swing apps must scale their fonts manually;
   there is no automatic mechanism. If we want to "fix" this properly, options
   include:
   - documenting the limitation;
   - detecting the display scale in `MultilineLabel` (e.g. compare
     `GraphicsDevice` bounds with a known reference) and deriving fonts
     accordingly — note the X11 protocol cannot convey fractional scaling
     reliably, so any approach is heuristic.
