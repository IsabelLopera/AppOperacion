package com.example.appoperaciones.Servicios;

import android.os.Handler;
import android.os.Looper;

import com.example.appoperaciones.Clases.MonitoreoTienda;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MonitoreoService {

    private static final String MONITOREO_URL = "https://www.tiendapizzaamericana.co/ProyectoPizzaAmericana/ObtenerMonitoreoEstadoPedido";
    private static final ExecutorService executor = Executors.newCachedThreadPool();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Gson gson = new Gson();

    public interface CallbackMonitoreo {
        void onResult(List<MonitoreoTienda> monitoreos);
        void onError(Exception e);
    }

    public void obtenerMonitoreo(CallbackMonitoreo callback) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(MONITOREO_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(12000);
                conn.setDoInput(true);
                conn.setRequestProperty("Accept", "application/json");

                int code = conn.getResponseCode();
                InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
                if (code < 200 || code >= 300) {
                    throw new IOException("Código HTTP " + code);
                }

                StringBuilder sb = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                }

                Type listType = new TypeToken<List<MonitoreoTienda>>() {}.getType();
                List<MonitoreoTienda> monitoreos = gson.fromJson(sb.toString(), listType);
                List<MonitoreoTienda> segura = monitoreos != null ? monitoreos : new ArrayList<>();
                mainHandler.post(() -> callback.onResult(segura));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }
}
