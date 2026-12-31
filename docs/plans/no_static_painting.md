# Plan: Remove static painting methods from WidthTextLayout

## Context
`WidthTextLayout` currently exposes static helper methods for painting and preferred size calculation:
- `static void paintText(JComponent c, Graphics g, String text, Insets insets, int wLimit, boolean enabled, Color background, float lineSpacing, Set<Character> separators)`
- `private static void paintText2(...)` – internal implementation
- `static Dimension calcPreferredSize(JComponent c, Insets insets, FontMetrics fm, String text, int wLimit, float lineSpacing, Set<Character> separators)`
- `private static Dimension calcPreferredSize2(...)` – internal implementation
- `private static int maxLinesForComponent(JComponent c)`

These static methods are used by the public static API in `MultilineLabel`:
- `MultilineLabel.calculatePreferredSize(...)`
- `MultilineLabel.paintText(...)`

The goal is to eliminate static painting / size calculation in `WidthTextLayout` and move the logic into instance methods, making `WidthTextLayout` a true instance-based layout object.

## Confirmed decisions
- The static painting/size calculation helpers in `WidthTextLayout` are removed entirely.
- The public static methods `MultilineLabel.calculatePreferredSize(...)` and `MultilineLabel.paintText(...)` are removed entirely (no deprecation step).
- Breaking changes are acceptable; there are no external consumers of the removed API.

## Current design
- `WidthTextLayout` extends `AbstractTextLayout`.
- Instance fields: `label`, `textToRender`.
- Instance methods:
  - `Dimension calcPreferredSize(int expectedLabelWidth)` – currently delegates to static `calcPreferredSize2`
  - `void paintText(Graphics g)` – currently delegates to static `paintText2`
- Static helpers perform the actual work using parameters passed in.

## Desired design
- `WidthTextLayout` should keep only instance state and behavior.
- Painting and size calculation should use instance fields `label` and `textToRender` instead of receiving all parameters statically.
- No static methods that perform painting or size calculation should remain in `WidthTextLayout`.
- The public static API in `MultilineLabel` is gone; all painting/size calculation goes through `TextLayout` instances.

## Steps

### 1. Audit usages
- Search for references to `WidthTextLayout.paintText`, `WidthTextLayout.calcPreferredSize`, `WidthTextLayout.maxLinesForComponent`.
- Current usages:
  - `MultilineLabel.calculatePreferredSize` → `WidthTextLayout.calcPreferredSize`
  - `MultilineLabel.paintText` → `WidthTextLayout.paintText`
  - Tests using `MultilineLabel.calculatePreferredSize`
  - No direct external usage of `WidthTextLayout` static methods besides via `MultilineLabel`.

### 2. Refactor `WidthTextLayout`
- Remove static methods:
  - `paintText(...)`
  - `paintText2(...)`
  - `calcPreferredSize(...)`
  - `calcPreferredSize2(...)`
  - `maxLinesForComponent(...)`
- Update instance method `calcPreferredSize(int expectedLabelWidth)`:
  - Previously: `return calcPreferredSize2(label, insets, fm, textToRender, wLimit, label.getLineSpacing(), label.getMaxLines(), label.getSeparators());`
  - New: inline the logic from `calcPreferredSize2` using instance fields:
    - `label.getInsets()`
    - `label.getFontMetrics(label.getFont())`
    - `label.getLineSpacing()`
    - `label.getMaxLines()`
    - `label.getSeparators()`
    - `textToRender`
    - `expectedLabelWidth`
  - Compute `textWidthLimit`, iterate with `getNextLine(label, ...)` and accumulate max line width and line count, then return `MultilineUtils.toDimension(...)`.
- Update instance method `paintText(Graphics g)`:
  - Previously: `paintText2(label, g, textToRender, label.getInsets(), label.getWidth(), label.isEnabled(), label.getBackground(), label.getLineSpacing(), label.getMaxLines(), label.getSeparators());`
  - New: inline logic from `paintText2` using instance fields:
    - Early exit if `textToRender.isEmpty()`
    - Compute `wLimitText`, `fm`, `x`, `y`, `yIncrement`
    - Loop with `getNextLine(label, ...)` and draw via `drawString` / `drawStringInDisabledStyle`
- Keep helper methods that are truly static and stateless:
  - `getSeparatorIndex`, `isWhitespace`, `getNextLine`, `getStringWidth`, `drawString`, `drawStringInDisabledStyle`, `getTextPreferredHeight` – these are fine as static/utility.

### 3. Remove `MultilineLabel` public static API
- Delete `MultilineLabel.calculatePreferredSize(JComponent, Insets, FontMetrics, String, int, float)`.
- Delete `MultilineLabel.paintText(JComponent, Graphics, String, Insets, int, boolean, Color, float)`.
- Remove imports that become unused as a result (`requireNonNull` and any others).

### 4. Update tests
- `MultilineLabelTest.calculatePreferredSize_*` tests currently call `MultilineLabel.calculatePreferredSize`.
  - Replace with assertions on `label.getPreferredSize()` after configuring the label's text, width limit, insets, and line spacing, so the same sizing behavior is verified through the instance path.
- `WidthTextLayoutTest` uses `WidthTextLayout.getNextLine` which is acceptable – `getNextLine` remains a static utility.
- Run `mvn test` to confirm no failures.

### 5. Verify no other references
- Grep for `WidthTextLayout.paintText`, `WidthTextLayout.calcPreferredSize` in `src/main/java` and `src/test/java`.
- Ensure no other modules or files import or reference the removed methods.

### 6. Documentation
- Update README and Javadoc that reference the static methods (e.g., the README note that `MultilineLabel` provides static methods for painting on other components).
- Note the breaking removal of the static painting API in the release notes.