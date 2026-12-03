package com.example.appoperaciones.Servicios;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Cliente HTTP para consumir los servlets de Actas Digitales en ProyectoPizzaAmericana:
 *  - ObtenerTiposActaAPP
 *  - ObtenerActasAPP
 *  - GuardarActaAPP
 */
public class ActasApiClient {

    private static final String BASE_URL = "https://tiendapizzaamericana.co/ProyectoPizzaAmericana";
    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");

    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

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
        String url = BASE_URL + "/GuardarActaAPP";
        executor.execute(() -> {
            RequestBody body = RequestBody.create(payload.toString(), JSON_MEDIA_TYPE);
            Request request = new Request.Builder()
                    .url(url)
                    .post(body)
                    .build();
            try (Response response = client.newCall(request).execute()) {
                ResponseBody respBody = response.body();
                String raw = respBody != null ? respBody.string() : "";
                if (!response.isSuccessful()) {
                    postError(callback, "Error HTTP " + response.code() + " al guardar acta.");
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
            }
        });
    }

    private static void executeGet(String url, ApiCallback<JSONObject> callback) {
        executor.execute(() -> {
            Request request = new Request.Builder().url(url).get().build();
            try (Response response = client.newCall(request).execute()) {
                ResponseBody respBody = response.body();
                String raw = respBody != null ? respBody.string() : "";
                if (!response.isSuccessful()) {
                    postError(callback, "Error HTTP " + response.code() + " en el servicio.");
                    return;
                }
                JSONObject json = new JSONObject(raw);
                mainHandler.post(() -> callback.onSuccess(json));
            } catch (IOException e) {
                postError(callback, "Sin conexión con el servidor: " + e.getMessage());
            } catch (Exception e) {
                postError(callback, "Respuesta inválida del servidor: " + e.getMessage());
            }
        });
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
