package com.devavaxp.kardex;

import javafx.beans.binding.DoubleExpression;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;

import java.util.Map;

/** Íconos de línea en una cuadrícula de 24: solo trazo, sin relleno; el color lo pone el CSS (.icono). */
final class Iconos {

    private static final Map<String, String> TRAZOS = Map.ofEntries(
            Map.entry("menu", "M4 11.2L12 4l8 7.2 M6 9.6V20h12V9.6 M10 20v-5.5h4V20"),
            Map.entry("principal", "M2 9.2L12 4.5l10 4.7-10 4.7z M6.2 11.4v4.8c0 1.5 2.6 2.8 5.8 2.8s5.8-1.3 5.8-2.8v-4.8 M22 9.2v5.6"),
            Map.entry("patio", "M8.5 3h7 M10 3v6.2L4.9 18.1A2 2 0 0 0 6.6 21h10.8a2 2 0 0 0 1.7-2.9L14 9.2V3 M7.4 14h9.2"),
            Map.entry("salir", "M14 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4 M9 8l-4 4 4 4 M5 12h10"),
            Map.entry("reticula", "M4 4.5h5a1 1 0 0 1 1 1V9a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V5.5a1 1 0 0 1 1-1z"
                    + " M15 4.5h5a1 1 0 0 1 1 1V9a1 1 0 0 1-1 1h-5a1 1 0 0 1-1-1V5.5a1 1 0 0 1 1-1z"
                    + " M15 14h5a1 1 0 0 1 1 1v3.5a1 1 0 0 1-1 1h-5a1 1 0 0 1-1-1V15a1 1 0 0 1 1-1z M10 7.2h4 M6.5 10v6.8H14"),
            Map.entry("horario", "M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z M4 10h16 M8.5 3v4 M15.5 3v4"),
            Map.entry("luna", "M20.3 14.3A8.5 8.5 0 1 1 9.7 3.7a6.8 6.8 0 0 0 10.6 10.6z"),
            Map.entry("sol", "M8 12a4 4 0 1 0 8 0a4 4 0 1 0-8 0z M12 2.5v2 M12 19.5v2 M2.5 12h2 M19.5 12h2"
                    + " M5.3 5.3l1.4 1.4 M17.3 17.3l1.4 1.4 M18.7 5.3l-1.4 1.4 M6.7 17.3l-1.4 1.4"),
            Map.entry("opciones", "M4 7h9M17 7h3M4 17h3M11 17h9M15 5v4M9 15v4"),
            Map.entry("actualizar", "M20 4.5V9h-4.5 M4 19.5V15h4.5 M19.4 9A8 8 0 0 0 5.2 7.8L4.5 9 M4.6 15a8 8 0 0 0 14.2 1.2l.7-1.2"),
            Map.entry("imagen", "M5 4.5h14a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-11a2 2 0 0 1 2-2z"
                    + " M7.4 9.5a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0-3.2 0z M21 15.5l-5-5-8.5 9"),
            Map.entry("carpeta", "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"),
            Map.entry("reiniciar", "M4 4.5V9h4.5 M4.6 9a8 8 0 1 1-.6 3"),
            Map.entry("ruta", "M4 18a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0z M15 6a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0z"
                    + " M9 18h6.5a3 3 0 0 0 0-6h-7a3 3 0 0 1 0-6H15"),
            Map.entry("listo", "M5 12.5l4.8 4.8L19.5 7.5"),
            Map.entry("candado", "M7 11h10a1.5 1.5 0 0 1 1.5 1.5v6.5a1.5 1.5 0 0 1-1.5 1.5H7A1.5 1.5 0 0 1 5.5 19v-6.5A1.5 1.5 0 0 1 7 11z"
                    + " M8 11V7.5a4 4 0 0 1 8 0V11"),
            Map.entry("reloj", "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0-17 0z M12 7v5.2l3.3 2"),
            Map.entry("cerrar", "M6 6l12 12M18 6L6 18"),
            Map.entry("mas", "M12 5v14M5 12h14"),
            Map.entry("lapiz", "M4 20h4L19 9l-4-4L4 16z"),
            Map.entry("basura", "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"));

    private Iconos() {
    }

    /** Un ícono cuadrado de {@code tamano} px; cuenta toda la cuadrícula, así que todos quedan alineados. Sin nombre, ninguno. */
    static Node de(String nombre, double tamano) {
        return nombre == null ? null : de(nombre, new SimpleDoubleProperty(tamano));
    }

    static Node de(String nombre, DoubleExpression tamano) {
        SVGPath trazo = new SVGPath();
        trazo.setContent(TRAZOS.get(nombre));
        trazo.getStyleClass().add("icono");
        Group dibujo = new Group(new Rectangle(24, 24, Color.TRANSPARENT), trazo);
        dibujo.scaleXProperty().bind(tamano.divide(24));
        dibujo.scaleYProperty().bind(tamano.divide(24));
        return new Group(dibujo);
    }
}
