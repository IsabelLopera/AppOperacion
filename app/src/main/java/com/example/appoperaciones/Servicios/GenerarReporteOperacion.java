package com.example.appoperaciones.Servicios;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.os.AsyncTask;

import com.example.appoperaciones.Fragmentos.ReporteGeneralFragment;
import com.example.appoperaciones.ReportesOperacionActivity;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLEncoder;


public class GenerarReporteOperacion extends AsyncTask<String, Void, String> {

    Context context;
    public GenerarReporteOperacion(Context context)
    {
        this.context = context;
    }

    private ReportesOperacionActivity.AsyncTaskListener asyncTaskListener;

    public void setAsyncTaskListener(ReportesOperacionActivity.AsyncTaskListener listener) {
        asyncTaskListener = listener;
    }

    @Override
    protected void onPreExecute() {
        if (asyncTaskListener != null) {
            asyncTaskListener.showProgressBar();
        }
    }

    @Override
    protected String doInBackground(String... parametros) {
        String connstr = ApiConfig.url("GenerarReporteOperacion");
        HttpURLConnection http = null;
        BufferedReader reader = null;
        try {
            if (isCancelled()) return "";
            URL url = new URL(connstr);
            http = (HttpURLConnection) url.openConnection();
            http.setRequestMethod("POST");
            http.setConnectTimeout(10000);
            http.setReadTimeout(25000);
            http.setDoInput(true);
            int code = http.getResponseCode();
            if (code >= 400) {
                return "Error en servicio: HTTP " + code;
            }
            InputStream ips = http.getInputStream();
            reader = new BufferedReader(new InputStreamReader(ips, "ISO-8859-1"));
            StringBuilder sb = new StringBuilder();
            String line;
            while (!isCancelled() && (line = reader.readLine()) != null) {
                sb.append(line);
            }
            return isCancelled() ? "" : sb.toString();
        } catch (java.net.SocketTimeoutException e) {
            return "Error en servicio: Tiempo de espera agotado al consultar el reporte.";
        } catch (MalformedURLException e) {
            return "Error en servicio: URL Mal formada";
        } catch (IOException e) {
            return "Error en servicio: No se pudo conectar con el servidor.";
        } catch (Exception e) {
            return "Error en servicio: " + e.getMessage();
        } finally {
            try { if (reader != null) reader.close(); } catch (Exception ignored) {}
            if (http != null) http.disconnect();
        }
    }

    @Override
    protected void onCancelled() {
        if (asyncTaskListener != null) {
            asyncTaskListener.CloseProgressBar();
        }
    }

    @Override
    protected void onPostExecute(String s) {
        super.onPostExecute(s);
        if (isCancelled() || asyncTaskListener == null) return;
        asyncTaskListener.CloseProgressBar();
        asyncTaskListener.datos(s);
    }
}
