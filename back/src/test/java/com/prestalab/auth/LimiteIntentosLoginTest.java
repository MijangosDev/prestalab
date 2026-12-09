package com.prestalab.auth;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class LimiteIntentosLoginTest {

    /** Reloj que se puede adelantar a mano. */
    static class RelojManual extends Clock {
        private Instant ahora = Instant.parse("2026-01-01T10:00:00Z");

        void avanzar(Duration d) {
            ahora = ahora.plus(d);
        }

        @Override
        public Instant instant() {
            return ahora;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    private final RelojManual reloj = new RelojManual();
    private final LimiteIntentosLogin limite = new LimiteIntentosLogin(reloj);

    @Test
    void bloqueaAlLlegarAlMaximoYSeLiberaConElTiempo() {
        for (int i = 0; i < LimiteIntentosLogin.MAX_INTENTOS; i++) {
            limite.registrarFallo("Alumno@Prestalab.mx");
        }
        // No distingue mayúsculas
        assertThatThrownBy(() -> limite.verificar("alumno@prestalab.mx"))
                .isInstanceOf(DemasiadosIntentosException.class);

        reloj.avanzar(LimiteIntentosLogin.BLOQUEO.plusSeconds(1));
        assertThatCode(() -> limite.verificar("alumno@prestalab.mx")).doesNotThrowAnyException();
    }

    @Test
    void unLoginCorrectoReiniciaElContador() {
        for (int i = 0; i < LimiteIntentosLogin.MAX_INTENTOS - 1; i++) {
            limite.registrarFallo("alumno@prestalab.mx");
        }
        limite.registrarExito("alumno@prestalab.mx");
        limite.registrarFallo("alumno@prestalab.mx");
        assertThatCode(() -> limite.verificar("alumno@prestalab.mx")).doesNotThrowAnyException();
    }
}
