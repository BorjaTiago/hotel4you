package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javafx.css.CssParser;
import javafx.css.Declaration;
import javafx.css.ParsedValue;
import javafx.css.Rule;
import javafx.css.Selector;
import javafx.css.Size;
import javafx.css.Stylesheet;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Tests the shared style of all screens (H4Y-187). */
class StyleSheetTest {
    private static final Pattern BUTTON_CLASS = Pattern.compile("\\*\\.[a-z-]+-button");
    private static final Pattern STYLE_CLASS = Pattern.compile("styleClass=\"([^\"]*)\"");

    private static Stylesheet styleSheet;
    private static Path screenFolder;

    @BeforeAll
    static void loadStyleSheet() throws IOException, URISyntaxException {
        URL url = StyleSheetTest.class.getResource("style.css");
        styleSheet = new CssParser().parse(url);
        screenFolder = Path.of(url.toURI()).getParent();
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onLoadStyleSheet_useAtMostThreeButtonColors_whenButtonsAreStyled() {
        Set<String> colors = new HashSet<>();
        for (Rule rule : styleSheet.getRules()) {
            boolean onlyButtons = rule.getSelectors().stream()
                    .allMatch(selector -> BUTTON_CLASS.matcher(selector.toString()).matches());
            if (onlyButtons) {
                value(rule, "-fx-background-color").ifPresent(colors::add);
            }
        }

        assertTrue(colors.size() <= 3, "Button colors: " + colors);
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onLoadStyleSheet_styleEveryClass_whenScreenUsesClass() throws IOException {
        Set<String> missing = new TreeSet<>();
        try (Stream<Path> files = Files.list(screenFolder)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".fxml")).toList()) {
                Matcher matcher = STYLE_CLASS.matcher(Files.readString(file));
                while (matcher.find()) {
                    for (String styleClass : matcher.group(1).split(",")) {
                        if (findRule("*." + styleClass.trim()).isEmpty()) {
                            missing.add(styleClass.trim());
                        }
                    }
                }
            }
        }

        assertTrue(missing.isEmpty(), "Classes without style: " + missing);
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onLoadStyleSheet_dimButton_whenButtonIsDisabled() {
        Optional<Rule> rule = findRule("*.button:disabled");

        assertTrue(rule.isPresent());
        assertTrue(value(rule.get(), "-fx-opacity").isPresent());
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onLoadStyleSheet_markCurrentScreen_whenMenuButtonIsSelected() {
        assertTrue(findRule("*.navigation-button.selected").isPresent());
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onLoadStyleSheet_showFullMenuText_whenMenuIsShown() {
        double width = size(findRule("*.menu").orElseThrow(), "-fx-pref-width").orElseThrow();

        assertTrue(width >= 220, "Menu width: " + width);
    }

    @Test
    @Tag("H4Y-187-AC-2")
    void onLoadStyleSheet_showErrorAndSuccessDifferently_whenMessageIsShown() {
        String error = value(findRule("*.message").orElseThrow(), "-fx-text-fill").orElseThrow();
        String success = value(findRule("*.message-success").orElseThrow(), "-fx-text-fill").orElseThrow();

        assertNotEquals(error, success);
    }

    @Test
    @Tag("H4Y-187-AC-2")
    void onLoadStyleSheet_useBaseTextSize_whenMessageIsShown() {
        double size = size(findRule("*.message").orElseThrow(), "-fx-font-size").orElseThrow();

        assertEquals(13.0, size, 0.01);
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onLoadStyleSheet_showFieldBorder_whenFieldIsOnWhite() {
        assertTrue(contrast(color("*.text-field", "-fx-border-color"), Color.WHITE) >= 3.0);
        assertTrue(contrast(color("*.secondary-button", "-fx-border-color"), Color.WHITE) >= 3.0);
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onLoadStyleSheet_readHintText_whenFieldIsEmpty() {
        assertTrue(contrast(color("*.text-field", "-fx-prompt-text-fill"), Color.WHITE) >= 4.5);
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onLoadStyleSheet_readStepName_whenStepIsNotOpen() {
        assertTrue(contrast(color("*.steps *.tab-label", "-fx-text-fill"), Color.WHITE) >= 4.5);
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onLoadStyleSheet_limitWidth_whenWindowIsWide() {
        assertTrue(maxWidth("*.screen") <= 1280);
        assertTrue(maxWidth("*.screen *.button") <= 320);
    }

    private static double maxWidth(String selectorText) {
        return styleSheet.getRules().stream()
                .filter(rule -> rule.getSelectors().stream()
                        .anyMatch(selector -> selector.toString().equals(selectorText)))
                .map(rule -> size(rule, "-fx-max-width"))
                .flatMap(Optional::stream)
                .findFirst()
                .orElseThrow();
    }

    private static Color color(String selectorText, String property) {
        Rule rule = findRule(selectorText).orElseThrow();
        Object value = declaration(rule, property).orElseThrow().getParsedValue().convert(null);
        while (value instanceof Object[] values) {
            value = values[0];
        }
        return (Color) value;
    }

    /** Contrast ratio of WCAG 2.1: 4.5 for text, 3.0 for borders of fields and buttons. */
    private static double contrast(Color first, Color second) {
        double lighter = Math.max(luminance(first), luminance(second));
        double darker = Math.min(luminance(first), luminance(second));
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double luminance(Color color) {
        return 0.2126 * channel(color.getRed()) + 0.7152 * channel(color.getGreen())
                + 0.0722 * channel(color.getBlue());
    }

    private static double channel(double value) {
        return value <= 0.03928 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }

    private static Optional<Rule> findRule(String selectorText) {
        return styleSheet.getRules().stream()
                .filter(rule -> rule.getSelectors().stream()
                        .map(Selector::toString)
                        .anyMatch(text -> text.equals(selectorText)))
                .findFirst();
    }

    private static Optional<String> value(Rule rule, String property) {
        return declaration(rule, property).map(declaration -> {
            Object value = declaration.getParsedValue().convert(null);
            return value instanceof Object[] values ? Arrays.deepToString(values) : String.valueOf(value);
        });
    }

    private static Optional<Double> size(Rule rule, String property) {
        return declaration(rule, property).map(declaration -> {
            ParsedValue<?, ?> inner = (ParsedValue<?, ?>) declaration.getParsedValue().getValue();
            return ((Size) inner.getValue()).getValue();
        });
    }

    private static Optional<Declaration> declaration(Rule rule, String property) {
        List<Declaration> declarations = rule.getDeclarations();
        return declarations.stream()
                .filter(declaration -> declaration.getProperty().equals(property))
                .findFirst();
    }
}
