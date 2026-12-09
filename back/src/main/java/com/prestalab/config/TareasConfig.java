package com.prestalab.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa las tareas programadas (se pueden apagar con app.tareas.activas=false). */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.tareas.activas", havingValue = "true", matchIfMissing = true)
public class TareasConfig {
}
