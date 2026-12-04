package com.example.appoperaciones.Servicios;

import com.example.appoperaciones.BuildConfig;

/**
 * Punto único de configuración para las URLs del backend (ProyectoPizzaAmericana).
 * El valor se inyecta en compilación desde app/build.gradle:
 *  - Por defecto y release: https://www.tiendapizzaamericana.co/ProyectoPizzaAmericana
 *  - Opcional debug local: USE_LOCAL_API=true y LOCAL_API_URL en local.properties (no versionado en Git)
 */
public final class ApiConfig {

    public static final String BASE_URL = BuildConfig.BASE_URL;
    public static final boolean IS_LOCAL = BuildConfig.IS_LOCAL;

    private ApiConfig() {}

    public static String url(String endpoint) {
        if (endpoint == null || endpoint.isEmpty()) {
            return BASE_URL;
        }
        String clean = endpoint.startsWith("/") ? endpoint.substring(1) : endpoint;
        return BASE_URL + "/" + clean;
    }
}
