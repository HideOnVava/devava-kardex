package com.devavaxp.kardex;

import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;

/** Modo claro u oscuro: con cuál abre la app, cuál se recuerda y la barra de título de Windows. */
final class Tema {

    private static final Preferences AJUSTES = Preferences.userRoot().node("com/devavaxp/kardex");
    private static final String SO = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);

    private Tema() {
    }

    /** El que se eligió la última vez; si nunca se ha elegido, el del sistema. */
    static boolean oscuroAlAbrir() {
        String tema = AJUSTES.get("tema", "");
        return tema.isEmpty() ? sistemaOscuro() : tema.equals("oscuro");
    }

    static void recordar(boolean oscuro) {
        AJUSTES.put("tema", oscuro ? "oscuro" : "claro");
    }

    /** Se le pregunta al sistema con su propio comando: JavaFX no lo dice hasta la versión 22. */
    private static boolean sistemaOscuro() {
        List<String> orden = SO.startsWith("windows")
                ? List.of("reg", "query", "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize", "/v", "AppsUseLightTheme")
                : SO.contains("mac") ? List.of("defaults", "read", "-g", "AppleInterfaceStyle")
                : List.of("gsettings", "get", "org.gnome.desktop.interface", "color-scheme");
        try {
            Process p = new ProcessBuilder(orden).redirectErrorStream(true).start();
            if (!p.waitFor(2, TimeUnit.SECONDS)) {
                p.destroy();
                return false;
            }
            return diceOscuro(new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return false; // un escritorio sin ese comando: claro
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** Windows: "AppsUseLightTheme REG_DWORD 0x0"; macOS: "Dark"; GNOME: 'prefer-dark'. */
    static boolean diceOscuro(String respuesta) {
        return respuesta.contains("0x0") || respuesta.toLowerCase(Locale.ROOT).contains("dark");
    }

    /**
     * Windows deja blanca la barra de título aunque la app esté en modo oscuro: hay que pedírselo
     * a DWM para la ventana activa, y de paso darle el color de fondo de {@code raiz} (Windows 11),
     * para que se vea de una pieza. En Java 21 java.lang.foreign todavía es "preview"; por reflexión
     * funciona sin --enable-preview. Si algo falla, la barra se queda como estaba.
     */
    static void barraDeTitulo(Region raiz, boolean oscuro) {
        if (!SO.startsWith("windows") || raiz.getBackground() == null) return;
        Color fondo = (Color) raiz.getBackground().getFills().get(0).getFill();
        int bgr = (int) Math.round(fondo.getBlue() * 255) << 16 | (int) Math.round(fondo.getGreen() * 255) << 8
                | (int) Math.round(fondo.getRed() * 255);
        try {
            Object ventana = Nativo.VENTANA_ACTIVA.invoke();
            Nativo.atributo(ventana, 20, oscuro ? 1 : 0);   // DWMWA_USE_IMMERSIVE_DARK_MODE
            Nativo.atributo(ventana, 35, bgr);              // DWMWA_CAPTION_COLOR
        } catch (Throwable ignorada) {
            // Solo es adorno: sin esto la app funciona igual.
        }
    }

    /** Las dos funciones de Windows que hacen falta; se cargan la primera vez que se usan. */
    private static final class Nativo {

        private static final String F = "java.lang.foreign.";
        private static final Object ARENA, ENTERO;
        private static final MethodHandle PONER_ATRIBUTO;
        static final MethodHandle VENTANA_ACTIVA;

        static {
            try {
                Class<?> valor = Class.forName(F + "ValueLayout");
                ARENA = Class.forName(F + "Arena").getMethod("global").invoke(null);
                ENTERO = valor.getField("JAVA_INT").get(null);
                Object puntero = valor.getField("ADDRESS").get(null);
                VENTANA_ACTIVA = funcion("user32", "GetActiveWindow", puntero);
                PONER_ATRIBUTO = funcion("dwmapi", "DwmSetWindowAttribute", ENTERO, puntero, ENTERO, puntero, ENTERO);
            } catch (ReflectiveOperationException e) {
                throw new ExceptionInInitializerError(e);
            }
        }

        static void atributo(Object ventana, int cual, int valor) throws Throwable {
            Class<?> memoria = Class.forName(F + "MemorySegment");
            Object dato = Class.forName(F + "Arena").getMethod("allocate", long.class, long.class).invoke(ARENA, 4L, 4L);
            memoria.getMethod("set", Class.forName(F + "ValueLayout$OfInt"), long.class, int.class).invoke(dato, ENTERO, 0L, valor);
            PONER_ATRIBUTO.invoke(ventana, cual, dato, 4);
        }

        private static MethodHandle funcion(String dll, String nombre, Object regresa, Object... parametros)
                throws ReflectiveOperationException {
            Class<?> enlazador = Class.forName(F + "Linker"), firma = Class.forName(F + "FunctionDescriptor"),
                    tipo = Class.forName(F + "MemoryLayout"), buscador = Class.forName(F + "SymbolLookup");
            Object tipos = Array.newInstance(tipo, parametros.length);
            for (int i = 0; i < parametros.length; i++) Array.set(tipos, i, parametros[i]);
            Object opciones = Array.newInstance(Class.forName(F + "Linker$Option"), 0);
            Object biblioteca = buscador.getMethod("libraryLookup", String.class, Class.forName(F + "Arena")).invoke(null, dll, ARENA);
            Optional<?> direccion = (Optional<?>) buscador.getMethod("find", String.class).invoke(biblioteca, nombre);
            Method enlazar = enlazador.getMethod("downcallHandle", Class.forName(F + "MemorySegment"), firma, opciones.getClass());
            return (MethodHandle) enlazar.invoke(enlazador.getMethod("nativeLinker").invoke(null), direccion.orElseThrow(),
                    firma.getMethod("of", tipo, tipos.getClass()).invoke(null, regresa, tipos), opciones);
        }
    }
}
