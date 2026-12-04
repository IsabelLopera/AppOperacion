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

public class AprobarEgresoServicio  extends AsyncTask<String, Void, String>  {

    Context context;
    public AprobarEgresoServicio(Context context)
    {
        this.context = context;
    }


    @Override
    protected String doInBackground(String... parametros) {
        String idegreso = parametros[0];
        String idtienda = parametros[1];
        try {
            String data = URLEncoder.encode("idegreso", "UTF-8") + "=" + URLEncoder.encode(idegreso, "UTF-8")
                    + "&" + URLEncoder.encode("idtienda", "UTF-8") + "=" + URLEncoder.encode(idtienda, "UTF-8");
            return ServiceHttpHelper.postForm("AprobarEgresoServicio", data, "ISO-8859-1", "Error: ");
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }
}
