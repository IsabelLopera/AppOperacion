package com.example.appoperaciones.Clases;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.example.appoperaciones.Servicios.CRUDTiempoPedido;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Carga el catálogo de tiendas sin bloquear el hilo principal (evita congelamientos al abrir menús).
 */
public class TiendasAsyncHelper {

    private static final ExecutorService executor = Executors.newCachedThreadPool();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final String PREF_CACHE = "tiendas_menu_cache";
    private static final String KEY_JSON = "crud_tiempo_pedido_json";

    public static void cargarTiendasEnSpinner(Fragment fragment, Spinner spinner, String labelPrimero) {
        if (fragment == null || spinner == null || fragment.getContext() == null) return;
        Context appCtx = fragment.getContext().getApplicationContext();

        ArrayList<Tienda> inicial = new ArrayList<>();
        inicial.add(new Tienda(0, labelPrimero));

        // 1. Pintar caché si existe para respuesta instantánea
        try {
            SharedPreferences sp = appCtx.getSharedPreferences(PREF_CACHE, Context.MODE_PRIVATE);
            String cached = sp.getString(KEY_JSON, "");
            if (!cached.isEmpty()) {
                parsearTiendas(cached, inicial);
            }
        } catch (Exception ignored) {}

        aplicarAdapter(fragment, spinner, inicial);

        // 2. Actualizar en segundo plano sin bloquear UI
        executor.execute(() -> {
            try {
                String resp = new CRUDTiempoPedido(appCtx)
                        .executeOnExecutor(android.os.AsyncTask.THREAD_POOL_EXECUTOR).get();
                if (resp != null && resp.trim().startsWith("[")) {
                    ArrayList<Tienda> frescas = new ArrayList<>();
                    frescas.add(new Tienda(0, labelPrimero));
                    parsearTiendas(resp, frescas);

                    try {
                        appCtx.getSharedPreferences(PREF_CACHE, Context.MODE_PRIVATE)
                                .edit().putString(KEY_JSON, resp).apply();
                    } catch (Exception ignored) {}

                    mainHandler.post(() -> {
                        if (!fragment.isAdded() || fragment.getContext() == null) return;
                        int selAntes = spinner.getSelectedItemPosition();
                        aplicarAdapter(fragment, spinner, frescas);
                        if (selAntes > 0 && selAntes < frescas.size()) {
                            spinner.setSelection(selAntes, false);
                        }
                    });
                } else {
                    mainHandler.post(() -> {
                        if (!fragment.isAdded() || fragment.getContext() == null) return;
                        if (inicial.size() <= 1) {
                            Toast.makeText(fragment.getContext(), "No se pudieron cargar las tiendas", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            } catch (Exception e) {
                mainHandler.post(() -> {
                    if (!fragment.isAdded() || fragment.getContext() == null) return;
                    if (inicial.size() <= 1) {
                        Toast.makeText(fragment.getContext(), "Error de conexión cargando tiendas", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private static void parsearTiendas(String jsonStr, ArrayList<Tienda> destino) throws Exception {
        JSONArray arr = new JSONArray(jsonStr);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject obj = arr.getJSONObject(i);
            destino.add(new Tienda(obj.getInt("idtienda"), obj.getString("tienda")));
        }
    }

    private static void aplicarAdapter(Fragment fragment, Spinner spinner, ArrayList<Tienda> lista) {
        if (!fragment.isAdded() || fragment.getContext() == null) return;
        ArrayAdapter<Tienda> adapter = new ArrayAdapter<>(fragment.getContext(), android.R.layout.simple_spinner_item, lista);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }
}
