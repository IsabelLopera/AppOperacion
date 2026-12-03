package com.example.appoperaciones.Servicios;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Cliente HTTP nativo (HttpURLConnection, consistente con el resto de AppOperaciones)
 * para consumir los servlets de Actas Digitales en ProyectoPizzaAmericana:
 *  - ObtenerTiposActaAPP
 *  - ObtenerActasAPP
 *  - GuardarActaAPP
 */
public class ActasApiClient {

    private static final String BASE_URL = "https://www.tiendapizzaamericana.co/ProyectoPizzaAmericana";
    private static final int CONNECT_TIMEOUT_MS = 8000;
    private static final int READ_TIMEOUT_MS = 15000;

    private static final ExecutorService executor = Executors.newCachedThreadPool();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface ApiCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    public static void obtenerTiposYCatalogos(ApiCallback<JSONObject> callback) {
        String url = BASE_URL + "/ObtenerTiposActaAPP?incluir_catalogos=1";
        executeGet(url, new ApiCallback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject json) {
                if ("success".equalsIgnoreCase(json.optString("status"))) {
                    callback.onSuccess(json);
                } else {
                    callback.onError(json.optString("message", "No se pudieron cargar los tipos de acta."));
                }
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public static void listarActas(String fechaInicio,
                                   String fechaFin,
                                   Integer idTipoActa,
                                   Integer idTienda,
                                   String estado,
                                   ApiCallback<JSONArray> callback) {
        try {
            StringBuilder url = new StringBuilder(BASE_URL + "/ObtenerActasAPP?");
            url.append("fecha_inicio=").append(enc(fechaInicio));
            url.append("&fecha_fin=").append(enc(fechaFin));
            if (idTipoActa != null && idTipoActa > 0) {
                url.append("&idtipoacta=").append(idTipoActa);
            }
            if (idTienda != null) {
                url.append("&idtienda=").append(idTienda);
            }
            if (estado != null && !estado.isEmpty() && !"TODOS".equalsIgnoreCase(estado)) {
                url.append("&estado=").append(enc(estado));
            }

            executeGet(url.toString(), new ApiCallback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject json) {
                    if ("success".equalsIgnoreCase(json.optString("status"))) {
                        JSONArray arr = json.optJSONArray("data");
                        callback.onSuccess(arr != null ? arr : new JSONArray());
                    } else {
                        callback.onError(json.optString("message", "Error listando las actas."));
                    }
                }

                @Override
                public void onError(String message) {
                    callback.onError(message);
                }
            });
        } catch (Exception e) {
            postError(callback, "Error construyendo consulta: " + e.getMessage());
        }
    }

    public static void obtenerDetalleActa(int idActa, ApiCallback<JSONObject> callback) {
        String url = BASE_URL + "/ObtenerActasAPP?idacta=" + idActa;
        executeGet(url, new ApiCallback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject json) {
                if ("success".equalsIgnoreCase(json.optString("status")) && json.optJSONObject("data") != null) {
                    callback.onSuccess(json.optJSONObject("data"));
                } else {
                    callback.onError(json.optString("message", "No se pudo obtener el detalle del acta."));
                }
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public static void guardarActa(JSONObject payload, ApiCallback<JSONObject> callback) {
        String urlStr = BASE_URL + "/GuardarActaAPP";
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(urlStr);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
                conn.setReadTimeout(25000);
                conn.setDoInput(true);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setRequestProperty("Accept", "application/json");

                byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(bytes);
                    os.flush();
                }

                int code = conn.getResponseCode();
                InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
                String raw = readStream(is);
                if (code < 200 || code >= 300) {
                    postError(callback, "Error HTTP " + code + " al guardar acta.");
                    return;
                }
                JSONObject json = new JSONObject(raw);
                if ("success".equalsIgnoreCase(json.optString("status"))) {
                    mainHandler.post(() -> callback.onSuccess(json));
                } else {
                    postError(callback, json.optString("message", "El servidor rechazó el guardado del acta."));
                }
            } catch (Exception e) {
                postError(callback, "Error de comunicación al guardar: " + e.getMessage());
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static void executeGet(String urlStr, ApiCallback<JSONObject> callback) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(urlStr);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
                conn.setReadTimeout(READ_TIMEOUT_MS);
                conn.setDoInput(true);
                conn.setRequestProperty("Accept", "application/json");

                int code = conn.getResponseCode();
                InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
                String raw = readStream(is);
                if (code < 200 || code >= 300) {
                    postError(callback, "Error HTTP " + code + " en el servicio.");
                    return;
                }
                JSONObject json = new JSONObject(raw);
                mainHandler.post(() -> callback.onSuccess(json));
            } catch (Exception e) {
                postError(callback, "Sin conexión con el servidor: " + e.getMessage());
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static String readStream(InputStream is) throws Exception {
        if (is == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private static void postError(ApiCallback<?> callback, String message) {
        mainHandler.post(() -> callback.onError(message));
    }

    private static String enc(String val) {
        try {
            return URLEncoder.encode(val != null ? val : "", StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return "";
        }
    }
}
