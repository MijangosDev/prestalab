package com.prestalab.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Bloquea temporalmente un correo después de varios intentos fallidos seguidos,
 * para frenar ataques de adivinar contraseñas. Vive en memoria (una sola instancia del back).
 */
@Component
public class LimiteIntentosLogin {

    static final int MAX_INTENTOS = 5;
    static final Duration BLOQUEO = Duration.ofMinutes(15);

    private final Map<String, Registro> registros = new ConcurrentHashMap<>();
    private final Clock reloj;

    public LimiteIntentosLogin() {
        this(Clock.systemUTC());
    }

    LimiteIntentosLogin(Clock reloj) {
        this.reloj = reloj;
    }

    /** Lanza {@link DemasiadosIntentosException} si el correo está bloqueado. */
    public void verificar(String correo) {
        Registro r = registros.get(clave(correo));
        if (r != null && r.bloqueadoHasta() != null && reloj.instant().isBefore(r.bloqueadoHasta())) {
            long minutos = Math.max(1, Duration.between(reloj.instant(), r.bloqueadoHasta()).toMinutes());
            throw new DemasiadosIntentosException(
                    "Demasiados intentos fallidos. Intenta de nuevo en " + minutos + " minuto(s)");
        }
    }

    public void registrarFallo(String correo) {
        limpiarSiCrece();
        registros.compute(clave(correo), (k, r) -> {
            Instant ahora = reloj.instant();
            int fallos = (r == null || r.vencido(ahora)) ? 1 : r.fallos() + 1;
            Instant bloqueo = fallos >= MAX_INTENTOS ? ahora.plus(BLOQUEO) : null;
            return new Registro(fallos, ahora, bloqueo);
        });
    }

    public void registrarExito(String correo) {
        registros.remove(clave(correo));
    }

    /** Olvida todos los registros (usado por las pruebas). */
    void limpiar() {
        registros.clear();
    }

    private static String clave(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
    }

    private void limpiarSiCrece() {
        if (registros.size() > 10_000) {
            Instant ahora = reloj.instant();
            registros.entrySet().removeIf(e -> e.getValue().vencido(ahora));
        }
    }

    private record Registro(int fallos, Instant ultimoFallo, Instant bloqueadoHasta) {
        /** Los fallos se olvidan cuando pasa el tiempo de bloqueo sin nuevos intentos. */
        boolean vencido(Instant ahora) {
            Instant referencia = bloqueadoHasta != null ? bloqueadoHasta : ultimoFallo.plus(BLOQUEO);
            return ahora.isAfter(referencia);
        }
    }
}
