package com.example.appoperaciones.Clases;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Caché en memoria de catálogos (tipos de acta, empleados y tiendas) y utilidades de firmas
 * para el módulo de Actas Digitales en AppOperaciones.
 */
public class ActasCatalogos {

    public static class TipoActaItem {
        public final int idtipoacta;
        public final String codigo;
        public final String nombre;
        public final String tituloFormato;
        public final String codigoFormato;
        public final boolean usaConsecutivo;
        public final int consecutivoActual;
        public final JSONObject esquema;

        public TipoActaItem(JSONObject obj) {
            this.idtipoacta = obj.optInt("idtipoacta", 0);
            this.codigo = obj.optString("codigo", "");
            this.nombre = obj.optString("nombre", "");
            this.tituloFormato = obj.optString("titulo_formato", this.nombre);
            this.codigoFormato = obj.optString("codigo_formato", "");
            this.usaConsecutivo = obj.optBoolean("usa_consecutivo", false);
            this.consecutivoActual = obj.optInt("consecutivo_actual", 0);
            JSONObject esq = obj.optJSONObject("esquema");
            this.esquema = esq != null ? esq : new JSONObject();
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    public static class EmpleadoItem {
        public final int id;
        public final String documento;
        public final String nombreLargo;
        public final String cargo;

        public EmpleadoItem(JSONObject obj) {
            this.id = obj.optInt("id", 0);
            this.documento = obj.optString("documento", "");
            this.nombreLargo = obj.optString("nombre_largo", "");
            this.cargo = obj.optString("cargo", "");
        }

        @Override
        public String toString() {
            if (!cargo.isEmpty()) {
                return nombreLargo + " (" + cargo + ")";
            }
            return nombreLargo;
        }
    }

    public static class TiendaItem {
        public final int idtienda;
        public final String nombre;

        public TiendaItem(int idtienda, String nombre) {
            this.idtienda = idtienda;
            this.nombre = nombre;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    private static ActasCatalogos instance;

    private final List<TipoActaItem> tipos = new ArrayList<>();
    private final List<EmpleadoItem> empleados = new ArrayList<>();
    private final List<TiendaItem> tiendas = new ArrayList<>();
    private final Map<Integer, EmpleadoItem> empById = new HashMap<>();
    private static final String PREF_NAME = "actas_catalogos_cache";
    private static final String PREF_KEY_JSON = "catalogos_json_v2";

    private ActasCatalogos() {}

    public synchronized void saveToPrefs(Context context, JSONObject root) {
        if (context == null || root == null) return;
        try {
            SharedPreferences sp = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            sp.edit().putString(PREF_KEY_JSON, root.toString()).apply();
        } catch (Exception ignored) {}
    }

    public synchronized boolean loadFromPrefs(Context context) {
        if (context == null) return false;
        if (isReady()) return true;
        try {
            SharedPreferences sp = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String raw = sp.getString(PREF_KEY_JSON, "");
            if (!raw.isEmpty()) {
                updateFromResponse(new JSONObject(raw));
                return isReady();
            }
        } catch (Exception ignored) {}
        return false;
    }

    public static synchronized ActasCatalogos getInstance() {
        if (instance == null) {
            instance = new ActasCatalogos();
        }
        return instance;
    }

    public synchronized void updateFromResponse(JSONObject root) {
        if (root == null) return;

        JSONArray arrTipos = root.optJSONArray("tipos");
        if (arrTipos != null) {
            tipos.clear();
            for (int i = 0; i < arrTipos.length(); i++) {
                JSONObject obj = arrTipos.optJSONObject(i);
                if (obj != null) {
                    tipos.add(new TipoActaItem(obj));
                }
            }
        }

        JSONArray arrEmps = root.optJSONArray("empleados");
        if (arrEmps != null) {
            empleados.clear();
            empById.clear();
            for (int i = 0; i < arrEmps.length(); i++) {
                JSONObject obj = arrEmps.optJSONObject(i);
                if (obj != null) {
                    EmpleadoItem item = new EmpleadoItem(obj);
                    empleados.add(item);
                    empById.put(item.id, item);
                }
            }
        }

        JSONArray arrTiendas = root.optJSONArray("tiendas");
        if (arrTiendas != null) {
            tiendas.clear();
            for (int i = 0; i < arrTiendas.length(); i++) {
                JSONObject obj = arrTiendas.optJSONObject(i);
                if (obj != null) {
                    tiendas.add(new TiendaItem(obj.optInt("idtienda", 0), obj.optString("nombre", "")));
                }
            }
        }
    }

    public synchronized boolean isReady() {
        return !tipos.isEmpty();
    }

    public synchronized List<TipoActaItem> getTipos() {
        return new ArrayList<>(tipos);
    }

    public synchronized List<EmpleadoItem> getEmpleados() {
        return new ArrayList<>(empleados);
    }

    public synchronized List<TiendaItem> getTiendas() {
        return new ArrayList<>(tiendas);
    }

    public synchronized TipoActaItem findTipoById(int idtipoacta) {
        for (TipoActaItem t : tipos) {
            if (t.idtipoacta == idtipoacta) return t;
        }
        return null;
    }

    public synchronized EmpleadoItem findEmpleadoById(int idempleado) {
        return empById.get(idempleado);
    }

    public synchronized int findEmpleadoIdByDocumento(String documento) {
        if (documento == null || documento.trim().isEmpty()) return 0;
        String clean = documento.trim();
        for (EmpleadoItem e : empleados) {
            if (clean.equalsIgnoreCase(e.documento.trim())) {
                return e.id;
            }
        }
        return 0;
    }

    /**
     * Decodifica una firma Base64 (con o sin prefijo data:image/...;base64,) a Bitmap.
     */
    public static Bitmap decodeSignatureBitmap(String rawSignature) {
        if (rawSignature == null || rawSignature.trim().isEmpty()) {
            return null;
        }
        try {
            String clean = rawSignature.trim();
            int commaIdx = clean.indexOf(",");
            if (clean.startsWith("data:") && commaIdx > 0) {
                clean = clean.substring(commaIdx + 1);
            }
            byte[] decoded = Base64.decode(clean, Base64.DEFAULT);
            if (decoded == null || decoded.length == 0) return null;
            return BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Serializa la firma del SignatureView con prefijo Data URI PNG para compatibilidad total con Web y Móvil.
     */
    public static String encodeSignatureDataUri(SignatureView signatureView) {
        if (signatureView == null || !signatureView.isSigned()) {
            return "";
        }
        String b64 = signatureView.getBase64Signature();
        if (b64 == null || b64.isEmpty()) {
            return "";
        }
        if (b64.startsWith("data:image")) {
            return b64;
        }
        return "data:image/png;base64," + b64;
    }
}
