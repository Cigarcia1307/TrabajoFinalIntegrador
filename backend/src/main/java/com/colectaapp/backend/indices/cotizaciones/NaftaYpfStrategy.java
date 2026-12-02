package com.colectaapp.backend.indices.cotizaciones;

import com.colectaapp.backend.indices.Indice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Nafta súper YPF: fuente AUTOMÁTICA, datos abiertos oficiales.
 *
 * La Resolución 314/2016 obliga a las estaciones de servicio a informar sus precios;
 * la Secretaría de Energía los publica como CSV ("Precios en surtidor", datos.energia.gob.ar).
 * Esta strategy descarga ese CSV, filtra YPF + nafta súper + horario diurno + la provincia
 * configurada, se queda con los precios ACTUALIZADOS (los informados dentro de los
 * {@value #DIAS_VIGENCIA} días previos al dato más reciente, así una estación que no
 * actualiza hace meses no tira el valor para abajo) y toma la MEDIANA (así una estación
 * con un precio raro tampoco lo mueve). Guarda el resultado en memoria unas horas para
 * no descargar el archivo en cada consulta.
 *
 * Ojo: el dato es tan reciente como lo publique Energía; la fecha de la cotización
 * es la del precio más nuevo del archivo, no la de hoy.
 *
 * Si la URL no está configurada o la descarga falla, usa el último precio cargado
 * por un administrador.
 *
 * La descarga del CSV es pesada (puede tardar minutos), así que NUNCA se hace mientras
 * alguien espera una respuesta: se hace en segundo plano al arrancar y cada vez que vence
 * la caché. Mientras tanto, la consulta responde al instante con el último valor conocido
 * (o con el precio cargado a mano si todavía no hay ninguno).
 */
@Component
public class NaftaYpfStrategy implements CotizacionStrategy {

    private static final Logger log = LoggerFactory.getLogger(NaftaYpfStrategy.class);
    private static final Duration CACHE = Duration.ofHours(6);
    /** Si la descarga falla, se reintenta recién después de este tiempo. */
    private static final Duration REINTENTO = Duration.ofMinutes(30);
    /** Tope para una descarga: si se cuelga, se libera para poder reintentar. */
    private static final long LIMITE_DESCARGA_MINUTOS = 5;
    /** Precios informados hasta estos días antes del más reciente cuentan como actualizados. */
    static final int DIAS_VIGENCIA = 30;

    private final CotizacionCargadaService cargadas;
    private final String url;
    private final String provincia;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    private final ExecutorService segundoPlano = Executors.newCachedThreadPool(tarea -> {
        Thread hilo = new Thread(tarea, "nafta-ypf-descarga");
        hilo.setDaemon(true);
        return hilo;
    });
    private final AtomicBoolean descargando = new AtomicBoolean(false);

    private volatile Cotizacion enCache;
    private volatile Instant vencimientoCache = Instant.EPOCH;

    public NaftaYpfStrategy(
            CotizacionCargadaService cargadas,
            @Value("${app.cotizaciones.nafta-csv-url:}") String url,
            @Value("${app.cotizaciones.nafta-provincia:CAPITAL FEDERAL}") String provincia) {
        this.cargadas = cargadas;
        this.url = url;
        this.provincia = provincia;
    }

    @Override
    public Indice getIndice() {
        return Indice.NAFTA_YPF;
    }

    /** Al arrancar la aplicación ya empieza a bajar el CSV, así el primer usuario no espera. */
    @EventListener(ApplicationReadyEvent.class)
    public void precargar() {
        actualizarEnSegundoPlano();
    }

    @Override
    public Cotizacion obtenerCotizacionActual() {
        if (!hayUrl()) {
            log.info("app.cotizaciones.nafta-csv-url no está configurada: se usa el precio cargado a mano");
            return cargadas.ultimaObligatoria(getIndice());
        }
        Cotizacion conocida = enCache;
        if (conocida == null || Instant.now().isAfter(vencimientoCache)) {
            actualizarEnSegundoPlano();
        }
        // Responde ya: el último valor descargado, o el cargado a mano si todavía no hay ninguno.
        return conocida != null ? conocida : cargadas.ultimaObligatoria(getIndice());
    }

    /** Lanza la descarga si no hay otra en curso. No bloquea a quien la llama. */
    void actualizarEnSegundoPlano() {
        if (!hayUrl() || !descargando.compareAndSet(false, true)) {
            return;
        }
        CompletableFuture.supplyAsync(() -> {
                    try {
                        return descargarYCalcular();
                    } catch (Exception e) {
                        throw new IllegalStateException(e.getMessage(), e);
                    }
                }, segundoPlano)
                .orTimeout(LIMITE_DESCARGA_MINUTOS, TimeUnit.MINUTES)
                .whenComplete((cotizacion, error) -> {
                    if (error == null) {
                        enCache = cotizacion;
                        vencimientoCache = Instant.now().plus(CACHE);
                    } else {
                        log.warn("No se pudo obtener la nafta desde datos abiertos: {}", error.getMessage());
                        vencimientoCache = Instant.now().plus(REINTENTO);
                    }
                    descargando.set(false);
                });
    }

    private boolean hayUrl() {
        return url != null && !url.isBlank();
    }

    private Cotizacion descargarYCalcular() throws Exception {
        HttpRequest pedido = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMinutes(2))
                .GET()
                .build();
        HttpResponse<InputStream> respuesta = httpClient.send(pedido, HttpResponse.BodyHandlers.ofInputStream());
        if (respuesta.statusCode() != 200) {
            throw new IllegalStateException("El CSV respondió HTTP " + respuesta.statusCode());
        }

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(respuesta.body(), StandardCharsets.UTF_8))) {

            String encabezado = lector.readLine();
            if (encabezado == null) {
                throw new IllegalStateException("El CSV está vacío");
            }
            List<String> columnas = separar(sinBom(encabezado)).stream()
                    .map(c -> normalizar(c))
                    .toList();
            int colBandera = columna(columnas, "empresabandera");
            int colProducto = columna(columnas, "producto");
            int colPrecio = columna(columnas, "precio");
            int colFecha = columna(columnas, "fecha_vigencia");
            int colProvincia = columna(columnas, "provincia");
            int colHorario = columnas.indexOf("tipohorario"); // opcional

            String provinciaBuscada = normalizar(provincia);
            List<PrecioInformado> informados = new ArrayList<>();

            String linea;
            while ((linea = lector.readLine()) != null) {
                List<String> campos = separar(linea);
                if (campos.size() < columnas.size()) {
                    continue;
                }
                String producto = normalizar(campos.get(colProducto));
                boolean coincide = normalizar(campos.get(colBandera)).contains("ypf")
                        && producto.contains("nafta") && producto.contains("super")
                        && normalizar(campos.get(colProvincia)).equals(provinciaBuscada)
                        && (colHorario < 0 || normalizar(campos.get(colHorario)).startsWith("diurno"));
                if (!coincide) {
                    continue;
                }
                Double precio = numero(campos.get(colPrecio));
                if (precio == null || precio <= 0) {
                    continue;
                }
                informados.add(new PrecioInformado(precio, fecha(campos.get(colFecha))));
            }

            if (informados.isEmpty()) {
                throw new IllegalStateException("No hay precios de YPF nafta súper para " + provincia);
            }
            return calcular(informados);
        }
    }

    /** Un precio de una estación y desde cuándo rige (null si el CSV no trae una fecha válida). */
    record PrecioInformado(double precio, LocalDate fecha) {
    }

    /**
     * Mediana de los precios actualizados. Si ninguno tiene fecha, usa todos.
     * La fecha de la cotización es la del precio más reciente.
     */
    Cotizacion calcular(List<PrecioInformado> informados) {
        LocalDate masReciente = informados.stream()
                .map(PrecioInformado::fecha)
                .filter(f -> f != null)
                .max(LocalDate::compareTo)
                .orElse(null);

        List<Double> precios;
        if (masReciente == null) {
            precios = informados.stream().map(PrecioInformado::precio).toList();
        } else {
            LocalDate desde = masReciente.minusDays(DIAS_VIGENCIA);
            precios = informados.stream()
                    .filter(p -> p.fecha() != null && !p.fecha().isBefore(desde))
                    .map(PrecioInformado::precio)
                    .toList();
        }
        log.info("Nafta YPF {}: {} precios actualizados de {} informados (más reciente: {})",
                provincia, precios.size(), informados.size(), masReciente);

        return new Cotizacion(getIndice().getId(),
                masReciente != null ? masReciente : LocalDate.now(),
                mediana(precios), Cotizacion.AUTOMATICA);
    }

    // ── Ayudas para leer el CSV ─────────────────────────────────────────────

    private static int columna(List<String> columnas, String nombre) {
        int i = columnas.indexOf(nombre);
        if (i < 0) {
            throw new IllegalStateException("El CSV no tiene la columna " + nombre + " (columnas: " + columnas + ")");
        }
        return i;
    }

    /** Separa una línea CSV respetando los campos entre comillas (que pueden tener comas adentro). */
    static List<String> separar(String linea) {
        List<String> campos = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (c == '"') {
                if (entreComillas && i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                    actual.append('"'); // comilla escapada ("")
                    i++;
                } else {
                    entreComillas = !entreComillas;
                }
            } else if (c == ',' && !entreComillas) {
                campos.add(actual.toString());
                actual.setLength(0);
            } else {
                actual.append(c);
            }
        }
        campos.add(actual.toString());
        return campos;
    }

    /** Minúsculas, sin tildes y sin espacios sobrantes: "Nafta (súper)" → "nafta (super)". */
    static String normalizar(String texto) {
        String sinTildes = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT);
    }

    private static String sinBom(String texto) {
        return texto.startsWith("﻿") ? texto.substring(1) : texto;
    }

    private static Double numero(String texto) {
        try {
            return Double.parseDouble(texto.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** "2026-11-14 08:00:00" o "2026-11-14" → 2026-11-14. */
    private static LocalDate fecha(String texto) {
        String t = texto.trim();
        if (t.length() < 10) {
            return null;
        }
        try {
            return LocalDate.parse(t.substring(0, 10));
        } catch (Exception e) {
            return null;
        }
    }

    static double mediana(List<Double> valores) {
        List<Double> ordenados = valores.stream().sorted().toList();
        int medio = ordenados.size() / 2;
        double resultado = ordenados.size() % 2 == 1
                ? ordenados.get(medio)
                : (ordenados.get(medio - 1) + ordenados.get(medio)) / 2;
        return Math.round(resultado * 100) / 100.0;
    }
}
