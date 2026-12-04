package com.example.appoperaciones.Servicios;

import android.content.Context;
import android.os.AsyncTask;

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

public class InsertarEncabezadoEncuestaTiendasAPP extends AsyncTask<String, Void, String> {
    Context context;
    public InsertarEncabezadoEncuestaTiendasAPP(Context context)
    {
        this.context = context;
    }

    private ReportesOperacionActivity.AsyncTaskListener2 asyncTaskListener;

    public void setAsyncTaskListener(ReportesOperacionActivity.AsyncTaskListener2 listener) {
        asyncTaskListener = listener;
    }

    @Override
    protected void onPostExecute(String s) {
        super.onPostExecute(s);
        if (asyncTaskListener != null) {
            asyncTaskListener.datos(s);
        }
    }

    @Override
    protected String doInBackground(String... strings) {
        String idtienda = strings[0];
        String idempleado = strings[1];
        String idencuesta = strings[2];
        String nombreRecibe = strings.length > 3 ? strings[3] : "";
        String cargoRecibe = strings.length > 4 ? strings[4] : "";
        String medidasCorrectivas = strings.length > 5 ? strings[5] : "";
        String firma = strings.length > 6 ? strings[6] : "";
        String firmaInspector = strings.length > 7 ? strings[7] : "";
        try {
            StringBuilder dataBuilder = new StringBuilder();
            dataBuilder.append(URLEncoder.encode("idtienda", "UTF-8")).append("=").append(URLEncoder.encode(idtienda, "UTF-8"))
                       .append("&").append(URLEncoder.encode("idempleado", "UTF-8")).append("=").append(URLEncoder.encode(idempleado, "UTF-8"))
                       .append("&").append(URLEncoder.encode("idencuesta", "UTF-8")).append("=").append(URLEncoder.encode(idencuesta, "UTF-8"));

            if (!nombreRecibe.isEmpty()) {
                dataBuilder.append("&").append(URLEncoder.encode("nombre_recibe", "UTF-8")).append("=").append(URLEncoder.encode(nombreRecibe, "UTF-8"));
            }
            if (!cargoRecibe.isEmpty()) {
                dataBuilder.append("&").append(URLEncoder.encode("cargo_recibe", "UTF-8")).append("=").append(URLEncoder.encode(cargoRecibe, "UTF-8"));
            }
            if (!medidasCorrectivas.isEmpty()) {
                dataBuilder.append("&").append(URLEncoder.encode("medidas_correctivas", "UTF-8")).append("=").append(URLEncoder.encode(medidasCorrectivas, "UTF-8"));
            }
            if (!firma.isEmpty()) {
                dataBuilder.append("&").append(URLEncoder.encode("firma", "UTF-8")).append("=").append(URLEncoder.encode(firma, "UTF-8"));
            }
            if (!firmaInspector.isEmpty()) {
                dataBuilder.append("&").append(URLEncoder.encode("firma_inspector", "UTF-8")).append("=").append(URLEncoder.encode(firmaInspector, "UTF-8"));
            }

            return ServiceHttpHelper.postForm("InsertarEncabezadoEncuestaTiendasAPP", dataBuilder.toString(), "ISO-8859-1", "Error en servicio: ");
        } catch (Exception e) {
            return "Error en servicio: " + e.getMessage();
        }
    }
}
