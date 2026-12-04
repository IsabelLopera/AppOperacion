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

public class ObtenerEncuestaDetalleTiendasAPP extends AsyncTask<String, Void, String> {

    Context context;
    public ObtenerEncuestaDetalleTiendasAPP(Context context)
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
    protected String doInBackground(String... parametros) {
        String idencuesta = parametros[0];
        try {
            String data = URLEncoder.encode("idencuesta", "UTF-8") + "=" + URLEncoder.encode(idencuesta, "UTF-8");
            return ServiceHttpHelper.postForm("ObtenerEncuestaDetalleTiendasAPP", data, "ISO-8859-1", "Error en servicio: ");
        } catch (Exception e) {
            return "Error en servicio: " + e.getMessage();
        }
    }


}
