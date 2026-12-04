package com.example.appoperaciones.Servicios;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Helper compartido para peticiones HTTP POST de los servicios legacy con timeouts,
 * lectura con StringBuilder y limpieza de recursos para evitar bloqueos en la app.
 */
public final class ServiceHttpHelper {

    public static final int DEFAULT_CONNECT_TIMEOUT_MS = 10000;
    public static final int DEFAULT_READ_TIMEOUT_MS = 25000;

    private ServiceHttpHelper() {}

    public static String postForm(String endpoint, String encodedBody, String responseCharset, String errorPrefix) {
        return postRaw(endpoint, encodedBody, null, responseCharset, errorPrefix, DEFAULT_CONNECT_TIMEOUT_MS, DEFAULT_READ_TIMEOUT_MS);
    }

    public static String postJson(String endpoint, String jsonBody, String errorPrefix) {
        return postRaw(endpoint, jsonBody, "application/json; charset=UTF-8", "UTF-8", errorPrefix, DEFAULT_CONNECT_TIMEOUT_MS, DEFAULT_READ_TIMEOUT_MS);
    }

    public static String postRaw(String endpoint, String body, String contentType,
                                 String responseCharset, String errorPrefix,
                                 int connectTimeoutMs, int readTimeoutMs) {
        HttpURLConnection http = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(ApiConfig.url(endpoint));
            http = (HttpURLConnection) url.openConnection();
            http.setRequestMethod("POST");
            http.setConnectTimeout(connectTimeoutMs);
            http.setReadTimeout(readTimeoutMs);
            http.setDoInput(true);
            if (contentType != null && !contentType.isEmpty()) {
                http.setRequestProperty("Content-Type", contentType);
            }
            if (body != null) {
                http.setDoOutput(true);
                try (OutputStream ops = http.getOutputStream();
                     BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(ops, StandardCharsets.UTF_8))) {
                    writer.write(body);
                    writer.flush();
                }
            }

            int responseCode = http.getResponseCode();
            if (responseCode >= 400) {
                return errorPrefix + "HTTP " + responseCode;
            }

            InputStream ips = http.getInputStream();
            reader = new BufferedReader(new InputStreamReader(ips, responseCharset != null ? responseCharset : "ISO-8859-1"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } catch (SocketTimeoutException e) {
            return errorPrefix + "Tiempo de espera agotado en el servidor.";
        } catch (MalformedURLException e) {
            return errorPrefix + "URL mal formada";
        } catch (IOException e) {
            return errorPrefix + e.getMessage();
        } catch (Exception e) {
            return errorPrefix + e.getMessage();
        } finally {
            try { if (reader != null) reader.close(); } catch (Exception ignored) {}
            if (http != null) http.disconnect();
        }
    }
}
