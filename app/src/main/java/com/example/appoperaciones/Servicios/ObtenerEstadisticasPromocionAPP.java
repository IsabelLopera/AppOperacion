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

public class ObtenerEstadisticasPromocionAPP extends AsyncTask<String, Void, String> {

    Context context;
    public ObtenerEstadisticasPromocionAPP(Context context)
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
    protected void onPostExecute(String s) {
        super.onPostExecute(s);
        if (asyncTaskListener != null) {
            asyncTaskListener.CloseProgressBar();
            asyncTaskListener.datos(s);
        }
    }

        @Override
        protected String doInBackground(String... strings) {
            String fechainicial = strings[0];
            String fechafinal = strings[1];
            String idtienda = strings[2];
            String consoltienda = strings[3];
            String consolfecha = strings[4];
            try {
                String data = URLEncoder.encode("fechainicial", "UTF-8") + "=" + URLEncoder.encode(fechainicial, "UTF-8")
                        + "&" + URLEncoder.encode("fechafinal", "UTF-8") + "=" + URLEncoder.encode(fechafinal, "UTF-8")
                        + "&" + URLEncoder.encode("idtienda", "UTF-8") + "=" + URLEncoder.encode(idtienda, "UTF-8")
                        + "&" + URLEncoder.encode("consoltienda", "UTF-8") + "=" + URLEncoder.encode(consoltienda, "UTF-8")
                        + "&" + URLEncoder.encode("consolfecha", "UTF-8") + "=" + URLEncoder.encode(consolfecha, "UTF-8");
                return ServiceHttpHelper.postForm("ObtenerEstadisticasPromocionAPP", data, "ISO-8859-1", "Error: ");
            } catch (Exception e) {
                return "Error: " + e.getMessage();
            }
        }
}
