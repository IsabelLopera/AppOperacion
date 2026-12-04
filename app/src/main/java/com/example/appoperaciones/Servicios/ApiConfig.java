package com.example.appoperaciones.Servicios;

import com.example.appoperaciones.BuildConfig;

/**
 * Punto único de configuración para las URLs del backend (ProyectoPizzaAmericana).
 * El valor se inyecta en compilación desde app/build.gradle según la Build Variant:
 *  - produccion: https://www.tiendapizzaamericana.co/ProyectoPizzaAmericana (por defecto y release)
 *  - local:      LOCAL_API_URL definido en local.properties (no versionado en Git)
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
