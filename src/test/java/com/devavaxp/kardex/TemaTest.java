package com.devavaxp.kardex;

import javafx.scene.paint.Color;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemaTest {

    private static final String SUAVES = " -c0-soft -c1-soft -c2-soft -c3-soft -c4-soft -c5-soft -c6-soft -c7-soft";
    private static final String ESTADOS = " -ok-soft -curso-soft -mal-soft";

    /** Cada color de texto y los fondos donde se usa. */
    private static final Map<String, String> TEXTOS = Map.ofEntries(
            Map.entry("-text", "-bg -sheet -surface -surface-hover -track -border -accent-soft" + ESTADOS + SUAVES),
            Map.entry("-text-muted", "-bg -sheet -surface -surface-hover -track -border -accent-soft" + ESTADOS + SUAVES),
            Map.entry("-text-faint", "-sheet -surface"),
            Map.entry("-accent-text", "-accent-soft -thumb"),
            Map.entry("-on-accent", "-accent -accent-hover"),
            Map.entry("-tip-text", "-tip"),
            Map.entry("-ok", "-ok-soft -thumb"),
            Map.entry("-curso", "-curso-soft -thumb"),
            Map.entry("-mal", "-mal-soft -thumb -sheet -surface -surface-hover"),
            Map.entry("-ojo", "-bg -surface -surface-hover"),
            Map.entry("-on-cat", "-mal -c0 -c1 -c2 -c3 -c4 -c5 -c6 -c7"),
            Map.entry("white", "-hero"));

    @Test
    void losDosTemasDefinenLosMismosColores() throws IOException {
        assertEquals(colores(".root").keySet(), colores(".root.oscuro").keySet());
        assertEquals(colores(".en-patio").keySet(), colores(".oscuro.en-patio, .oscuro .en-patio").keySet());
    }

    /** Contraste mínimo de 4.5 (WCAG AA) en claro y oscuro, en Principal y en el patio. */
    @Test
    void losTextosSeLeen() throws IOException {
        Map<String, Color> claro = colores(".root"), oscuro = colores(".root.oscuro");
        Map<String, Color> claroPatio = new HashMap<>(claro), oscuroPatio = new HashMap<>(oscuro);
        claroPatio.putAll(colores(".en-patio"));
        oscuroPatio.putAll(colores(".oscuro.en-patio, .oscuro .en-patio"));
        StringBuilder ilegibles = new StringBuilder();
        Map.of("claro", claro, "oscuro", oscuro, "patio claro", claroPatio, "patio oscuro", oscuroPatio).forEach((tema, color) ->
                TEXTOS.forEach((texto, fondos) -> {
                    for (String fondo : fondos.split(" ")) {
                        double c = contraste(texto.equals("white") ? Color.WHITE : color.get(texto), color.get(fondo));
                        if (c < 4.5) ilegibles.append(String.format("%n%s: %s sobre %s = %.2f", tema, texto, fondo, c));
                    }
                }));
        assertEquals("", ilegibles.toString());
    }

    @Test
    void reconoceElModoOscuroDelSistema() {
        assertTrue(Tema.diceOscuro("\r\n    AppsUseLightTheme    REG_DWORD    0x0\r\n"));
        assertFalse(Tema.diceOscuro("\r\n    AppsUseLightTheme    REG_DWORD    0x1\r\n"));
        assertTrue(Tema.diceOscuro("Dark\n"));
        assertFalse(Tema.diceOscuro("The domain/default pair of (kCFPreferencesAnyApplication, AppleInterfaceStyle) does not exist\n"));
        assertTrue(Tema.diceOscuro("'prefer-dark'\n"));
        assertFalse(Tema.diceOscuro("'default'\n"));
    }

    /** Los colores con nombre del primer bloque de styles.css con ese selector. */
    private static Map<String, Color> colores(String selector) throws IOException {
        String css;
        try (InputStream in = KardexApp.class.getResourceAsStream("styles.css")) {
            css = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        int desde = css.indexOf("\n" + selector + " {");
        Map<String, Color> colores = new HashMap<>();
        Matcher m = Pattern.compile("(-[a-z][a-z0-9-]*): ([^;]+);").matcher(css.substring(desde, css.indexOf('}', desde)));
        while (m.find()) colores.put(m.group(1), Color.web(m.group(2)));
        return colores;
    }

    private static double contraste(Color a, Color b) {
        double x = luminancia(a) + 0.05, y = luminancia(b) + 0.05;
        return Math.max(x, y) / Math.min(x, y);
    }

    private static double luminancia(Color c) {
        return 0.2126 * lineal(c.getRed()) + 0.7152 * lineal(c.getGreen()) + 0.0722 * lineal(c.getBlue());
    }

    private static double lineal(double v) {
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
