package com.example.appoperaciones.Servicios;

import android.app.Dialog;
import android.content.Context;
import android.os.AsyncTask;

import com.example.appoperaciones.EncuestaTiendaActivity;
import com.example.appoperaciones.R;
import com.example.appoperaciones.ReportesOperacionActivity;

import org.json.JSONException;
import org.json.JSONObject;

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

public class InsertarDetalleEncuestaTiendasAPP extends AsyncTask<String, Void, String> {

    Context context;


    public InsertarDetalleEncuestaTiendasAPP(Context context) {
        this.context = context;
    }

    private EncuestaTiendaActivity.AsyncTaskListener asyncTaskListener;

    public void setAsyncTaskListener(EncuestaTiendaActivity.AsyncTaskListener listener) {
        asyncTaskListener = listener;
    }

    @Override
    protected void onPostExecute(String s) {
        super.onPostExecute(s);

        if (asyncTaskListener != null) {
            boolean exito = false;
            String mensaje = s;
            if (s != null && !s.contains("Error en servicio")) {

                try {
                    JSONObject ob = new JSONObject(s);
                    if (ob.optBoolean("success", false)) {
                        exito = true;
                        mensaje = "La encuesta se registró con éxito.";
                    } else if (ob.has("failed_count")) {
                        mensaje = "Registro incompleto. Se presentó un problema al intentar insertar " +
                                ob.getInt("failed_count") + " de las respuestas.";
                    } else {
                        mensaje = "Algo falló mientras se intentaba registrar las respuestas en el servidor.";
                    }

                } catch (JSONException e) {
                    mensaje = "Ocurrio un problema con la respuesta del servicio, verifique si la encuesta fue registrada correctamente.";
                }

            } else {
                mensaje = (s != null) ? s : "Error en servicio al registrar detalles de la encuesta.";
            }
            asyncTaskListener.datos(exito, mensaje);
        }
    }

    @Override
    protected String doInBackground(String... strings) {
        String lista = strings[0];
        return ServiceHttpHelper.postJson("InsertarDetalleEncuestaTiendasAPP", lista, "Error en servicio: ");
    }
}