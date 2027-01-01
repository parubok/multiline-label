package io.github.parubok.text.multiline;

import javax.swing.UIManager;

import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;

/**
 * Fixed font for tests.
 * <p>
 * The default L&F font is a logical font (e.g. {@code "Dialog"}) whose physical mapping (and thus the
 * font metrics) depends on the OS and may change between JDK versions. To make the tests that assert
 * exact pixel sizes portable, the tests use this font which is loaded from a TTF file bundled with
 * the test resources - its metrics are identical on any OS and any JDK.
 */
final class TestFonts {

    /**
     * Font used by the tests.
     *
     * @see #setAsDefaultLabelFont()
     */
    static final Font FONT = load("/fonts/DroidSans-Regular.ttf", 12f);

    /**
     * Makes the L&F default font (used by all components that don't have an explicit font, e.g.
     * {@link MultilineLabel}) the fixed test font. Should be called before any component is created.
     */
    static void setAsDefaultLabelFont() {
        // initialize the default look & feel first, so that it doesn't override our value later
        UIManager.getLookAndFeel();
        UIManager.put("Label.font", FONT);
    }

    private static Font load(String resource, float size) {
        try (InputStream in = TestFonts.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Font resource not found: " + resource);
            }
            return Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(size);
        } catch (IOException | FontFormatException e) {
            throw new IllegalStateException("Failed to load font: " + resource, e);
        }
    }

    private TestFonts() {
    }
}
