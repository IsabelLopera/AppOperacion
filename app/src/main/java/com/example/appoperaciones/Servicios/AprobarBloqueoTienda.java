package com.example.appoperaciones.Servicios;

import android.content.Context;
import android.os.AsyncTask;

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

public class AprobarBloqueoTienda  extends AsyncTask<String, Void, String> {
    Context context;
    public AprobarBloqueoTienda(Context context)
    {
        this.context = context;
    }


    @Override
    protected String doInBackground(String... parametros) {
        String idlogbloqueo = parametros[0];
        try {
            String data = URLEncoder.encode("idlogbloqueo", "UTF-8") + "=" + URLEncoder.encode(idlogbloqueo, "UTF-8");
            return ServiceHttpHelper.postForm("AprobarBloqueoTienda", data, "ISO-8859-1", "Error: ");
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }
}
