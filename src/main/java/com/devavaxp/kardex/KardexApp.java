package com.devavaxp.kardex;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Devava Kardex: la retícula con tu avance y tu horario, en una ventana. Desde el menú se entra
 * a Principal (tu avance real) o al Patio de juegos (una copia para probar y planear la ruta);
 * para pasar de uno al otro se vuelve al menú.
 */
public final class KardexApp extends Application {

    static final String NOMBRE = "Devava Kardex";

    /**
     * Retícula y horario sobre un kardex: Principal o el patio de juegos. {@code mapa}: la misma
     * retícula sin textos, para la lámina del menú.
     */
    private record Modo(Kardex kardex, String archivo, boolean patio, ReticulaView reticula, HorarioView horario,
                        ReticulaView mapa, StackPane vista) {}

    private Almacen almacen;
    private Modo historia, patio, modo;
    private String vista = "reticula";
    private final BooleanProperty oscuro = new SimpleBooleanProperty();
    private final ToggleGroup vistas = new ToggleGroup();
    private final StackPane raiz = new StackPane();
    private final HBox menu = new HBox();
    private final BorderPane sesion = new BorderPane();
    private final StackPane ficha = new StackPane();
    private final Label titulo = new Label();
    private final Label promedio = new Label(), creditos = new Label(), creditosNombre = new Label();
    private final Label carga = new Label(), cargaNombre = new Label();
    private final Label aviso = new Label();
    private final MenuButton semestre = new MenuButton();
    private final Tooltip cargaAyuda = new Tooltip();
    private final ProgressBar avance = new ProgressBar(0);
    private final PauseTransition borrarAviso = new PauseTransition(Duration.seconds(6));
    private final MenuItem reiniciar = accion("", "reiniciar", this::reiniciar);

    /** Barra del patio: la ruta semestre por semestre y en cuál terminarías. */
    private final HBox tira = new HBox();
    private final FlowPane rutaSemestres = new FlowPane(6, 6);
    private final Label rutaResumen = new Label(), rutaAviso = new Label();
    private final MenuButton armar = new MenuButton("Armar ruta");

    /** Capa encima de todo donde flota el panel de la materia elegida. */
    private final Pane capa = new Pane() {
        @Override
        protected void layoutChildren() {
            super.layoutChildren();
            ubicarPanel();
        }
    };
    private MateriaPanel panel;
    private Bounds ancla;

    @Override
    public void start(Stage stage) {
        almacen = new Almacen();
        oscuro.set(Tema.oscuroAlAbrir());
        Kardex h, p;
        try {
            h = almacen.cargar();
            p = almacen.cargarPatio(h);
        } catch (IOException | RuntimeException e) {
            error(null, "No pude abrir tus datos", e.getMessage() + "\n\nCarpeta: " + almacen.carpeta);
            Platform.exit();
            return;
        }
        Scene scene = new Scene(crearUI(h, p, almacen), 1280, 800);
        scene.getStylesheets().add(css());
        // Lo que se alcanza a ver al abrir o agrandar la ventana es del color del tema, no blanco.
        scene.fillProperty().bind(raiz.backgroundProperty().map(b -> b.getFills().get(0).getFill()).orElse(Color.WHITE));
        stage.setTitle(NOMBRE);
        stage.getIcons().add(icono(64));
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.focusedProperty().addListener((o, antes, activa) -> {
            if (activa) aplicarTema();
        });
        stage.show();
        aplicarTema();
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        if (almacen.aviso != null) info(stage, NOMBRE, almacen.aviso);
    }

    static String css() {
        return KardexApp.class.getResource("styles.css").toExternalForm();
    }

    Parent crearUI(Kardex h, Kardex p, Almacen almacen) {
        this.almacen = almacen;
        historia = modo(h, Almacen.HISTORIA, false);
        patio = modo(p, Almacen.PATIO, true);
        modo = historia;

        // El marco (riel y barra) y, adentro, la hoja con la retícula o el horario.
        BorderPane hoja = new BorderPane(new StackPane(historia.vista(), patio.vista()));
        hoja.setTop(tira());
        hoja.getStyleClass().add("hoja");
        BorderPane contenido = new BorderPane(hoja);
        contenido.setTop(barra());
        sesion.setLeft(riel());
        sesion.setCenter(contenido);
        capa.setPickOnBounds(false);
        aviso.getStyleClass().add("aviso");
        aviso.setMouseTransparent(true);
        aviso.visibleProperty().bind(aviso.textProperty().isNotEmpty());
        StackPane.setAlignment(aviso, Pos.BOTTOM_CENTER);
        raiz.getChildren().setAll(menu(), sesion, capa, aviso);
        // Un clic fuera del panel lo cierra (y sigue su camino: si fue en otra materia, la abre).
        raiz.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            if (panel != null && !(e.getTarget() instanceof Node n && dentroDe(n, panel))) cerrarPanel();
        });
        raiz.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) cerrarPanel();
        });
        borrarAviso.setOnFinished(e -> aviso.setText(""));
        oscuro.addListener(o -> aplicarTema());
        aplicarTema();
        mostrar(vista);
        volverAlMenu();
        return raiz;
    }

    private void aplicarTema() {
        clase(raiz, "oscuro", oscuro.get());
        if (ventana() == null) return;
        raiz.applyCss(); // para que el fondo ya sea el del tema nuevo
        Tema.barraDeTitulo(raiz, oscuro.get());
    }

    /** Cambia entre claro y oscuro; dice a cuál se cambia. */
    private Button botonTema(String aClaro, String aOscuro) {
        Button b = new Button();
        b.textProperty().bind(Bindings.when(oscuro).then(aClaro).otherwise(aOscuro));
        b.graphicProperty().bind(Bindings.when(oscuro).then(Iconos.de("sol", 20)).otherwise(Iconos.de("luna", 20)));
        b.setOnAction(e -> {
            oscuro.set(!oscuro.get());
            Tema.recordar(oscuro.get());
        });
        return b;
    }

    // ------------------------------------------------------------------
    // Menú: Principal o Patio de juegos
    // ------------------------------------------------------------------

    /**
     * El nombre arriba y las opciones a la izquierda; a la derecha, una lámina con la retícula de
     * la opción elegida, sin textos. Todo crece con la ventana: la letra base es una fracción de
     * la altura y el CSS usa em.
     */
    private HBox menu() {
        DoubleBinding base = Bindings.createDoubleBinding(() -> Math.max(11, menu.getHeight() / 56), menu.heightProperty());
        ImageView logo = new ImageView(icono(256));
        logo.setSmooth(true);
        logo.fitWidthProperty().bind(base.multiply(4.6));
        logo.fitHeightProperty().bind(base.multiply(4.6));
        Label nombre = new Label(NOMBRE);
        nombre.getStyleClass().add("menu-titulo");
        VBox opciones = new VBox(
                opcion("Principal", "principal", base, () -> entrar("historia")),
                opcion("Patio de juegos", "patio", base, () -> entrar("patio")),
                opcion("Salir", "salir", base, Platform::exit));
        opciones.getStyleClass().add("menu-opciones");
        VBox centro = new VBox(logo, nombre, opciones);
        centro.setAlignment(Pos.CENTER_LEFT);
        Button tema = botonTema("Modo claro", "Modo oscuro");
        tema.getStyleClass().add("flat");
        BorderPane columna = new BorderPane(centro);
        columna.setBottom(tema);
        columna.getStyleClass().add("menu-columna");

        // El mapa llena el alto de la lámina y se recorta en la orilla derecha.
        Pane lamina = new Pane(historia.mapa(), patio.mapa()) {
            @Override
            protected void layoutChildren() {
                double alto = getHeight() * 1.04, x = getWidth() * 0.05;
                for (Node mapa : getChildren()) mapa.resizeRelocate(x, 0, alto * historia.mapa().proporcion(), alto);
            }
        };
        lamina.getStyleClass().add("lamina");
        Rectangle recorte = new Rectangle();
        recorte.widthProperty().bind(lamina.widthProperty());
        recorte.heightProperty().bind(lamina.heightProperty());
        recorte.arcWidthProperty().bind(base.multiply(2.4));
        recorte.arcHeightProperty().bind(base.multiply(2.4));
        lamina.setClip(recorte);
        lamina.setMinWidth(0);
        HBox.setHgrow(lamina, Priority.ALWAYS);

        menu.getChildren().setAll(columna, lamina);
        menu.getStyleClass().add("menu-inicio");
        menu.styleProperty().bind(Bindings.createStringBinding(
                () -> String.format(Locale.ROOT, "-fx-font-size: %.1fpx;", base.get()), base));
        return menu;
    }

    /**
     * Una opción del menú. El mouse encima la selecciona, igual que las flechas; Enter, Espacio o
     * clic la abren. La lámina muestra la retícula de la seleccionada.
     */
    private Button opcion(String texto, String icono, DoubleBinding base, Runnable accion) {
        Button b = new Button(texto, Iconos.de(icono, base.multiply(1.9)));
        b.getStyleClass().addAll("opcion", icono);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setOnMouseEntered(e -> b.requestFocus());
        b.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) b.fire();
        });
        b.setOnAction(e -> accion.run());
        b.focusedProperty().addListener((o, antes, elegida) -> {
            if (!elegida || icono.equals("salir")) return;
            clase(menu, "en-patio", icono.equals("patio"));
            historia.mapa().setVisible(!icono.equals("patio"));
            patio.mapa().setVisible(icono.equals("patio"));
        });
        return b;
    }

    void entrar(String cual) {
        cerrarPanel();
        modo = cual.equals("patio") ? patio : historia;
        historia.vista().setVisible(modo == historia);
        patio.vista().setVisible(modo == patio);
        titulo.setText(modo.patio() ? "Patio de juegos" : "Principal");
        titulo.setTooltip(modo.patio() ? new Tooltip("Pruebas libres: nada de aquí cambia Principal.") : null);
        ficha.getChildren().setAll(Iconos.de(modo.patio() ? "patio" : "principal", 21));
        reiniciar.setText(modo.patio() ? "Vaciar el patio…" : "Reiniciar avance…");
        clase(raiz, "en-patio", modo.patio());
        tira.setVisible(modo.patio());
        tira.setManaged(modo.patio());
        menu.setVisible(false);
        sesion.setVisible(true);
        ((Node) vistas.getSelectedToggle()).requestFocus();
        refrescar();
        aparecer(sesion);
    }

    void volverAlMenu() {
        cerrarPanel();
        clase(raiz, "en-patio", false);
        historia.mapa().refrescar();
        patio.mapa().refrescar();
        sesion.setVisible(false);
        menu.setVisible(true);
        // La primera opción queda seleccionada: Enter entra directo.
        Platform.runLater(() -> menu.lookup(".opcion").requestFocus());
    }

    private static String promedioTexto(Kardex k) {
        double p = k.promedio();
        return Double.isNaN(p) ? "—" : String.format(Locale.ROOT, "%.2f", p);
    }

    private Modo modo(Kardex k, String archivo, boolean esPatio) {
        ReticulaView r = new ReticulaView(k, esPatio, this::abrir), mapa = new ReticulaView(k, false, (m, n) -> { });
        HorarioView h = new HorarioView(k, this::cambio, this::abrir);
        mapa.getStyleClass().add("mapa");
        mapa.setMouseTransparent(true);
        return new Modo(k, archivo, esPatio, r, h, mapa, new StackPane(r, h));
    }

    /** A la izquierda: volver al menú, las dos vistas y, abajo, el tema y las opciones. */
    private VBox riel() {
        Button alMenu = new Button("Menú", Iconos.de("menu", 20));
        alMenu.setOnAction(e -> volverAlMenu());
        Region relleno = new Region();
        VBox.setVgrow(relleno, Priority.ALWAYS);

        MenuItem sync = accion("Actualizar grupos del ITL", "actualizar", () -> { });
        sync.setOnAction(e -> actualizarGrupos(sync));
        reiniciar.getStyleClass().add("danger");
        MenuButton opciones = new MenuButton("Opciones", Iconos.de("opciones", 20), sync,
                accion("Exportar imagen…", "imagen", this::exportar),
                accion("Abrir carpeta de datos", "carpeta", () -> getHostServices().showDocument(almacen.carpeta.toUri().toString())),
                new SeparatorMenuItem(), reiniciar);
        opciones.setPopupSide(Side.RIGHT);

        VBox riel = new VBox(alMenu, new Separator(), vista("reticula", "Retícula"), vista("horario", "Horario"),
                relleno, botonTema("Claro", "Oscuro"), opciones);
        riel.getStyleClass().add("riel");
        return riel;
    }

    private ToggleButton vista(String cual, String texto) {
        ToggleButton b = new ToggleButton(texto, Iconos.de(cual, 20));
        b.setToggleGroup(vistas);
        b.setUserData(cual);
        b.setOnAction(e -> mostrar(cual));
        return b;
    }

    /** Arriba: en qué sección estás y tus números. */
    private HBox barra() {
        ficha.getStyleClass().add("ficha");
        titulo.getStyleClass().add("titulo");

        // El medidor va partido en 60, 70 y 80 %: especialidad, servicio social y residencia.
        double ancho = 150, alto = 8;
        Pane medidor = new Pane(avance);
        medidor.setPrefWidth(ancho);
        medidor.setMaxHeight(alto);
        avance.setManaged(false);
        avance.resizeRelocate(0, 0, ancho, alto);
        for (int p : new int[]{60, 70, 80}) {
            Region corte = new Region();
            corte.getStyleClass().add("corte");
            corte.setManaged(false);
            corte.resizeRelocate(Math.round(ancho * p / 100) - 1, 0, 2, alto);
            medidor.getChildren().add(corte);
        }
        creditos.getStyleClass().add("dato-valor");
        HBox filaCreditos = new HBox(12, creditos, medidor);
        filaCreditos.setAlignment(Pos.CENTER_LEFT);
        Tooltip.install(filaCreditos, new Tooltip(
                "60 %: " + Kardex.creditosPara(60) + " créditos (materias de especialidad)\n"
                        + "70 %: " + Kardex.creditosPara(70) + " créditos (servicio social)\n"
                        + "80 %: " + Kardex.creditosPara(80) + " créditos (residencia)"));

        for (int s = 1; s <= Ruta.LIMITE; s++) {
            int n = s;
            semestre.getItems().add(accion(s + "°", null, () -> {
                modo.kardex().datos.semestre = n;
                cambio();
            }));
        }

        Region relleno = new Region();
        HBox.setHgrow(relleno, Priority.ALWAYS);
        carga.setTooltip(cargaAyuda);
        cargaNombre.setMaxWidth(160); // lleva el nombre del horario, que puede ser largo
        HBox barra = new HBox(ficha, titulo, relleno, indicador(new Label("Promedio"), promedio),
                indicador(creditosNombre, filaCreditos), indicador(cargaNombre, carga), indicador(new Label("Semestre"), semestre));
        barra.getStyleClass().add("barra");
        // En ventanas angostas (1024 px) los datos se juntan para que ningún texto se recorte.
        barra.widthProperty().addListener(o -> clase(barra, "angosta", barra.getWidth() < 1150));
        return barra;
    }

    private HBox tira() {
        Label nombre = new Label("Ruta", Iconos.de("ruta", 18));
        nombre.getStyleClass().add("ruta-titulo");
        rutaResumen.getStyleClass().add("ruta-resumen");
        rutaAviso.getStyleClass().add("panel-alerta");
        for (Label l : List.of(rutaResumen, rutaAviso)) {
            l.setWrapText(true);
            l.setMaxWidth(320);
        }
        rutaAviso.managedProperty().bind(rutaAviso.textProperty().isNotEmpty());
        VBox resumen = new VBox(2, rutaResumen, rutaAviso);
        resumen.setAlignment(Pos.CENTER_RIGHT);
        // Los semestres se acomodan en otra línea si no caben; lo demás nunca se recorta.
        rutaSemestres.setAlignment(Pos.CENTER_LEFT);
        rutaSemestres.setMinWidth(0);
        HBox.setHgrow(rutaSemestres, Priority.ALWAYS);
        Button copiar = new Button("Copiar de Principal");
        copiar.setOnAction(e -> copiarHistoria());
        armar.getStyleClass().add("primary");
        for (Region r : List.of(nombre, resumen, armar, copiar)) r.setMinWidth(Region.USE_PREF_SIZE);
        tira.getChildren().setAll(nombre, rutaSemestres, resumen, copiar, armar);
        tira.getStyleClass().add("tira");
        return tira;
    }

    private static VBox indicador(Label nombre, Node valor) {
        nombre.getStyleClass().add("dato-nombre");
        valor.getStyleClass().add("dato-valor");
        VBox v = new VBox(nombre, valor);
        v.getStyleClass().add("indicador");
        v.setMinWidth(Region.USE_PREF_SIZE);
        return v;
    }

    /** Guarda y vuelve a pintar. Todo cambio del usuario pasa por aquí. */
    void cambio() {
        rutaAviso.setText("");
        try {
            almacen.guardar(modo.archivo(), modo.kardex());
        } catch (IOException e) {
            error(ventana(), "No pude guardar", e.getMessage());
        }
        refrescar();
    }

    void refrescar() {
        Kardex k = modo.kardex();
        modo.reticula().refrescar();
        modo.horario().refrescar();
        promedio.setText(promedioTexto(k));
        int cr = k.creditosAprobados();
        creditos.setText(cr + " / " + Kardex.CREDITOS_TOTALES);
        creditosNombre.setText("Créditos · " + 100 * cr / Kardex.CREDITOS_TOTALES + " %");
        avance.setProgress(Math.min(1, cr / (double) Kardex.CREDITOS_TOTALES));
        clase(avance, "complete", cr >= Kardex.CREDITOS_TOTALES);
        cargaNombre.setText("Carga · " + k.activo());
        int c = k.carga(), maximo = k.cargaMaxima();
        carga.setText(c + " / " + maximo);
        // Solo un aviso: las materias se agregan de una en una. No aplica al final de la carrera.
        boolean bajo = c > 0 && c < Kardex.CARGA_MINIMA && maximo >= Kardex.CARGA_MINIMA
                && Kardex.CREDITOS_TOTALES - cr >= Kardex.CARGA_MINIMA;
        clase(carga, "bajo", bajo);
        cargaAyuda.setText("Mínimo " + Kardex.CARGA_MINIMA + " y máximo " + maximo + " créditos"
                + (bajo ? ": llevas menos del mínimo." : "."));
        semestre.setText(k.datos.semestre + "°");
        if (modo.patio()) refrescarRuta();
        if (panel != null) modo.reticula().resaltar(panel.materia().clave(), true);
    }

    void mostrar(String cual) {
        cerrarPanel();
        boolean cambia = !vista.equals(cual);
        vista = cual;
        for (Modo m : List.of(historia, patio)) {
            m.reticula().setVisible(vista.equals("reticula"));
            m.horario().setVisible(vista.equals("horario"));
        }
        vistas.getToggles().forEach(t -> t.setSelected(vista.equals(t.getUserData())));
        if (cambia) aparecer(modo.vista());
    }

    // ------------------------------------------------------------------
    // Patio: ruta
    // ------------------------------------------------------------------

    private void refrescarRuta() {
        Kardex k = patio.kardex();
        Ruta.Resultado r = Ruta.evaluar(k);
        rutaSemestres.getChildren().clear();
        for (Ruta.Semestre s : r.semestres()) {
            boolean mal = s.error() != null || s.materias().stream().anyMatch(m -> r.errores().containsKey(m.clave()));
            Region punto = new Region();
            punto.getStyleClass().addAll("punto", mal ? "error" : Ruta.color(k, s.numero()));
            Label l = new Label(s.numero() + "° · " + s.creditos() + " cr", punto);
            l.getStyleClass().add("ruta-semestre");
            clase(l, "error", mal);
            String materias = s.materias().stream().map(Kardex.Materia::nombre).collect(Collectors.joining("\n"));
            Tooltip t = new Tooltip(materias + (s.error() != null ? "\n\n" + s.error() : mal ? "\n\nHay materias que rompen alguna regla (en rojo)." : ""));
            t.setShowDelay(Duration.millis(300));
            Tooltip.install(l, t);
            rutaSemestres.getChildren().add(l);
        }
        rutaResumen.setText(r.semestres().isEmpty() ? "Sin ruta: usa «Armar ruta» o elige en qué semestre cursarías cada materia."
                : r.faltan() > 0 ? "Faltan " + r.faltan() + (r.faltan() == 1 ? " materia" : " materias") + " por acomodar"
                : "Terminas en el " + r.termina() + "°" + (r.termina() > Ruta.LIMITE ? ", pasa del límite de " + Ruta.LIMITE : ""));

        List<MenuItem> items = new ArrayList<>();
        items.add(accion("Lo antes posible", null, () -> armarRuta(0)));
        for (int s = Ruta.masPronto(k); s <= Ruta.LIMITE; s++) { // antes de eso es imposible
            int objetivo = s;
            items.add(accion("Terminar en el " + s + "°", null, () -> armarRuta(objetivo)));
        }
        items.add(new SeparatorMenuItem());
        items.add(accion("Borrar la ruta", null, () -> {
            k.datos.ruta.clear();
            cambio();
        }));
        armar.getItems().setAll(items);
    }

    private void armarRuta(int objetivo) {
        cerrarPanel();
        String problema = Ruta.armar(patio.kardex(), objetivo);
        cambio();
        rutaAviso.setText(problema == null ? "" : problema);
    }

    private void copiarHistoria() {
        if (!confirmar(ventana(), "Copiar de Principal",
                "El patio se reemplaza por una copia de tu avance en Principal y se borra la ruta.", "Copiar", false)) return;
        cerrarPanel();
        patio.kardex().reemplazar(historia.kardex().copia());
        cambio();
    }

    // ------------------------------------------------------------------
    // Panel de la materia
    // ------------------------------------------------------------------

    void abrir(Kardex.Materia m, Node desde) {
        cerrarPanel();
        panel = new MateriaPanel(modo.kardex(), m, modo.patio(), this::cambio, this::cerrarPanel);
        ancla = capa.sceneToLocal(desde.localToScene(desde.getBoundsInLocal()));
        capa.getChildren().setAll(panel);
        aparecer(panel);
        modo.reticula().resaltar(m.clave(), true);
    }

    void cerrarPanel() {
        if (panel == null) return;
        modo.reticula().resaltar(panel.materia().clave(), false);
        capa.getChildren().clear();
        panel = null;
    }

    /** A un lado de la materia (derecha, o izquierda si no cabe) y siempre dentro de la ventana. */
    private void ubicarPanel() {
        if (panel == null || ancla == null) return;
        double w = panel.prefWidth(-1), h = Math.min(panel.prefHeight(w), capa.getHeight() - 16);
        double x = ancla.getMaxX() + 10;
        if (x + w > capa.getWidth() - 8) x = ancla.getMinX() - 10 - w;
        x = Math.max(8, Math.min(x, capa.getWidth() - 8 - w));
        double y = Math.max(8, Math.min(ancla.getMinY(), capa.getHeight() - 8 - h));
        panel.resizeRelocate(x, y, w, h);
    }

    private static boolean dentroDe(Node n, Node padre) {
        for (Node p = n; p != null; p = p.getParent()) if (p == padre) return true;
        return false;
    }

    // ------------------------------------------------------------------
    // Opciones
    // ------------------------------------------------------------------

    private void actualizarGrupos(MenuItem boton) {
        boton.setDisable(true);
        avisar("Actualizando grupos del ITL…", false);
        Set<String> claves = modo.kardex().plan.stream().map(Kardex.Materia::clave).collect(Collectors.toSet());
        Thread hilo = new Thread(() -> {
            try {
                Map<String, List<Kardex.Grupo>> oferta = SyncITL.descargar(claves);
                Platform.runLater(() -> {
                    try {
                        almacen.guardarOferta(oferta);
                    } catch (IOException e) {
                        error(ventana(), "No pude guardar los grupos", e.getMessage());
                    }
                    historia.kardex().setOferta(oferta);
                    patio.kardex().setOferta(oferta);
                    refrescar();
                    avisar("Grupos actualizados: " + oferta.values().stream().mapToInt(List::size).sum(), true);
                });
            } catch (IOException | RuntimeException e) {
                Platform.runLater(() -> {
                    avisar("", true);
                    error(ventana(), "No pude actualizar los grupos", e.getMessage());
                });
            } finally {
                Platform.runLater(() -> boton.setDisable(false));
            }
        }, "sync-itl");
        hilo.setDaemon(true);
        hilo.start();
    }

    private void avisar(String texto, boolean temporal) {
        aviso.setText(texto);
        borrarAviso.stop();
        if (temporal) borrarAviso.playFromStart();
    }

    private void exportar() {
        boolean enReticula = vista.equals("reticula");
        FileChooser fc = new FileChooser();
        fc.setTitle("Exportar imagen");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Imagen PNG", "*.png"));
        fc.setInitialFileName(enReticula ? (modo.patio() ? "Ruta.png" : "Retícula.png") : modo.kardex().activo() + ".png");
        File destino = fc.showSaveDialog(ventana());
        if (destino == null) return;
        WritableImage imagen = enReticula ? modo.reticula().imagen() : modo.horario().imagen();
        try {
            ImageIO.write(SwingFXUtils.fromFXImage(imagen, null), "png", destino);
            avisar("Imagen guardada", true);
        } catch (IOException e) {
            error(ventana(), "No pude exportar la imagen", e.getMessage());
        }
    }

    private void reiniciar() {
        boolean ok = modo.patio()
                ? confirmar(ventana(), "Vaciar el patio", "El patio queda en blanco, como alumno de primer semestre. Principal no cambia.", "Vaciar", true)
                : confirmar(ventana(), "Reiniciar avance",
                "Se borran tus calificaciones, materias reprobadas y todos tus horarios. No se puede deshacer.", "Reiniciar", true);
        if (!ok) return;
        cerrarPanel();
        modo.kardex().reiniciar();
        cambio();
    }

    private Window ventana() {
        return capa.getScene() == null ? null : capa.getScene().getWindow();
    }

    // ------------------------------------------------------------------
    // Utilidades de interfaz
    // ------------------------------------------------------------------

    /** Pone o quita una clase de estilo. */
    static void clase(Node n, String clase, boolean si) {
        if (!si) n.getStyleClass().remove(clase);
        else if (!n.getStyleClass().contains(clase)) n.getStyleClass().add(clase);
    }

    static MenuItem accion(String texto, String icono, Runnable alElegir) {
        MenuItem item = new MenuItem(texto, Iconos.de(icono, 16));
        item.setMnemonicParsing(false);
        item.setOnAction(e -> alElegir.run());
        return item;
    }

    private static void aparecer(Node n) {
        FadeTransition entrada = new FadeTransition(Duration.millis(150), n);
        entrada.setFromValue(0);
        entrada.setToValue(1);
        entrada.play();
    }

    /** Botones mutuamente excluyentes; {@code opciones} son pares {valor, texto}. Siempre hay uno activo. */
    static HBox segmentado(String actual, Consumer<String> alCambiar, String[][] opciones) {
        ToggleGroup grupo = new ToggleGroup();
        HBox fila = new HBox();
        fila.getStyleClass().add("segmented");
        for (String[] opcion : opciones) {
            ToggleButton b = new ToggleButton(opcion[1]);
            b.setToggleGroup(grupo);
            b.setUserData(opcion[0]);
            b.getStyleClass().add("op-" + opcion[0]);
            b.setSelected(opcion[0].equals(actual));
            b.setFocusTraversable(false);
            fila.getChildren().add(b);
        }
        grupo.selectedToggleProperty().addListener((obs, antes, ahora) -> {
            if (ahora == null) {
                if (antes != null) grupo.selectToggle(antes);
                return;
            }
            alCambiar.accept(String.valueOf(ahora.getUserData()));
        });
        return fila;
    }

    /** "ZAPATA DAVILA JOSE LUIS" → "Zapata Davila Jose Luis". */
    static String nombrePropio(String texto) {
        if (texto == null || texto.isBlank() || texto.toUpperCase(Locale.ROOT).contains("ASIGNAR")) return "Por asignar";
        StringBuilder b = new StringBuilder();
        for (String p : texto.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (!b.isEmpty()) b.append(' ');
            boolean menor = !b.isEmpty() && Set.of("de", "del", "la", "las", "los", "y").contains(p);
            b.append(menor ? p : Character.toUpperCase(p.charAt(0)) + p.substring(1));
        }
        return b.toString();
    }

    /** 13.5 → "13:30". */
    static String hora(double h) {
        int minutos = (int) Math.round(h * 60);
        return minutos / 60 + ":" + String.format("%02d", minutos % 60);
    }

    // ------------------------------------------------------------------
    // Diálogos con el estilo de la app
    // ------------------------------------------------------------------

    private static void estilo(Dialog<?> d, Window dueno) {
        DialogPane p = d.getDialogPane();
        p.getStylesheets().add(css());
        // Los colores de la ventana; sin ventana (no se pudieron abrir los datos), los que tocarían.
        p.getStyleClass().addAll(dueno != null ? dueno.getScene().getRoot().getStyleClass()
                : Tema.oscuroAlAbrir() ? List.of("oscuro") : List.of());
        d.setGraphic(null);
        d.initOwner(dueno);
        p.getScene().getWindow().focusedProperty().addListener((o, antes, activa) -> {
            if (activa) Tema.barraDeTitulo(p, p.getStyleClass().contains("oscuro"));
        });
    }

    static void info(Window dueno, String titulo, String mensaje) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, mensaje);
        a.setTitle(titulo);
        a.setHeaderText(titulo);
        estilo(a, dueno);
        a.showAndWait();
    }

    static void error(Window dueno, String titulo, String mensaje) {
        Alert a = new Alert(Alert.AlertType.ERROR, mensaje);
        a.setTitle(titulo);
        a.setHeaderText(titulo);
        estilo(a, dueno);
        a.showAndWait();
    }

    static boolean confirmar(Window dueno, String titulo, String mensaje, String boton, boolean destructivo) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, mensaje);
        a.setTitle(titulo);
        a.setHeaderText(titulo);
        ButtonType si = new ButtonType(boton, ButtonBar.ButtonData.OK_DONE);
        a.getButtonTypes().setAll(si, new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE));
        estilo(a, dueno);
        if (destructivo) a.getDialogPane().lookupButton(si).getStyleClass().add("danger");
        return a.showAndWait().filter(r -> r == si).isPresent();
    }

    /** Pide un texto no vacío; vacío si se cancela. */
    static Optional<String> pedirTexto(Window dueno, String titulo, String etiqueta, String inicial) {
        TextInputDialog d = new TextInputDialog(inicial);
        d.setTitle(titulo);
        d.setHeaderText(titulo);
        d.setContentText(etiqueta);
        estilo(d, dueno);
        return d.showAndWait().map(String::trim).filter(s -> !s.isEmpty());
    }

    /** Se carga de un archivo porque JavaFX ignora, sin avisar, los íconos de ventana dibujados al vuelo. */
    private static Image icono(int tamano) {
        return new Image(KardexApp.class.getResource("icon.png").toExternalForm(), tamano, tamano, true, true);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
