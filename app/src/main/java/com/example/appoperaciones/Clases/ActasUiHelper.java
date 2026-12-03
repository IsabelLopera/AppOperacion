package com.example.appoperaciones.Clases;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.appoperaciones.Clases.ActasCatalogos.EmpleadoItem;
import com.example.appoperaciones.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Utilidades de interfaz reutilizables (selectores con búsqueda, fecha/hora, firma modal y HTML de impresión)
 * para las pantallas de Actas Digitales.
 */
public class ActasUiHelper {

    public interface OnEmpleadoSelectedListener {
        void onSelected(EmpleadoItem empleado);
    }

    public interface OnTextSelectedListener {
        void onSelected(String value);
    }

    public interface OnSignatureCapturedListener {
        void onCaptured(String dataUri);
    }

    public static void showSearchableEmpleadoDialog(Context context,
                                                    String title,
                                                    List<EmpleadoItem> empleados,
                                                    OnEmpleadoSelectedListener listener) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(context, 16);
        root.setPadding(pad, pad, pad, pad);

        EditText etSearch = new EditText(context);
        etSearch.setHint("Buscar por nombre, cédula o cargo...");
        etSearch.setSingleLine(true);
        etSearch.setBackgroundResource(R.drawable.bg_signature_box);
        int innerPad = dp(context, 10);
        etSearch.setPadding(innerPad, innerPad, innerPad, innerPad);
        root.addView(etSearch, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ListView listView = new ListView(context);
        LinearLayout.LayoutParams lvParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 320));
        lvParams.topMargin = dp(context, 10);
        root.addView(listView, lvParams);

        List<EmpleadoItem> filtered = new ArrayList<>(empleados);
        ArrayAdapter<EmpleadoItem> adapter = new ArrayAdapter<>(context, android.R.layout.simple_list_item_1, filtered);
        listView.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String q = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                filtered.clear();
                for (EmpleadoItem e : empleados) {
                    if (q.isEmpty()
                            || e.nombreLargo.toLowerCase(Locale.ROOT).contains(q)
                            || e.documento.toLowerCase(Locale.ROOT).contains(q)
                            || e.cargo.toLowerCase(Locale.ROOT).contains(q)) {
                        filtered.add(e);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(title != null ? title : "Seleccionar Colaborador")
                .setView(root)
                .setNeutralButton("Limpiar selección", (d, w) -> {
                    if (listener != null) listener.onSelected(null);
                })
                .setNegativeButton("Cerrar", null)
                .create();

        listView.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < filtered.size() && listener != null) {
                listener.onSelected(filtered.get(position));
            }
            dialog.dismiss();
        });

        dialog.show();
    }

    public static void showSignatureDialog(Context context,
                                           String title,
                                           OnSignatureCapturedListener listener) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_firma_acta, null);
        TextView tvTitle = view.findViewById(R.id.tv_dialog_firma_titulo);
        SignatureView sv = view.findViewById(R.id.dialog_signature_view);
        Button btnLimpiar = view.findViewById(R.id.btn_dialog_firma_limpiar);
        Button btnCancelar = view.findViewById(R.id.btn_dialog_firma_cancelar);
        Button btnGuardar = view.findViewById(R.id.btn_dialog_firma_guardar);

        if (title != null && !title.isEmpty()) {
            tvTitle.setText(title);
        }

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(view)
                .setCancelable(false)
                .create();

        btnLimpiar.setOnClickListener(v -> sv.clear());
        btnCancelar.setOnClickListener(v -> dialog.dismiss());
        btnGuardar.setOnClickListener(v -> {
            if (!sv.isSigned()) {
                Toast.makeText(context, "Por favor dibuje la firma antes de guardar.", Toast.LENGTH_SHORT).show();
                return;
            }
            String dataUri = ActasCatalogos.encodeSignatureDataUri(sv);
            if (listener != null) {
                listener.onCaptured(dataUri);
            }
            dialog.dismiss();
        });

        dialog.show();
    }

    public static void showDatePicker(Context context, String currentDate, OnTextSelectedListener listener) {
        Calendar cal = Calendar.getInstance();
        if (currentDate != null && currentDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
            try {
                String[] p = currentDate.split("-");
                cal.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
            } catch (Exception ignored) {}
        }
        DatePickerDialog dlg = new DatePickerDialog(
                context,
                (view, year, month, dayOfMonth) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(year, month, dayOfMonth);
                    String formatted = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(picked.getTime());
                    if (listener != null) listener.onSelected(formatted);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        dlg.show();
    }

    public static void showTimePicker(Context context, String currentTime, OnTextSelectedListener listener) {
        Calendar cal = Calendar.getInstance();
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        int minute = cal.get(Calendar.MINUTE);
        if (currentTime != null && currentTime.matches("\\d{2}:\\d{2}")) {
            try {
                String[] p = currentTime.split(":");
                hour = Integer.parseInt(p[0]);
                minute = Integer.parseInt(p[1]);
            } catch (Exception ignored) {}
        }
        TimePickerDialog dlg = new TimePickerDialog(
                context,
                (view, h, m) -> {
                    String formatted = String.format(Locale.US, "%02d:%02d", h, m);
                    if (listener != null) listener.onSelected(formatted);
                },
                hour, minute, true
        );
        dlg.show();
    }

    public static int estadoColor(String estado) {
        if ("Firmada".equalsIgnoreCase(estado)) return 0xFF0F766E;
        if ("Cerrada".equalsIgnoreCase(estado)) return 0xFF047857;
        if ("Borrador".equalsIgnoreCase(estado)) return 0xFF64748B;
        return 0xFF1D4ED8; // En Seguimiento
    }

    public static int dp(Context context, int dp) {
        float density = context.getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    /**
     * Genera HTML institucional para vista previa / impresión o guardado como PDF desde Android.
     */
    public static String buildPrintableHtml(JSONObject acta) {
        String codigo = acta.optString("tipo_codigo", "");
        String tituloFormato = acta.optString("titulo_formato", acta.optString("tipo_nombre", "ACTA DIGITAL"));
        String codigoFormato = acta.optString("codigo_formato", "");
        String numActa = acta.isNull("numero_acta") ? ("#" + acta.optInt("idacta")) : ("N° " + acta.optInt("numero_acta"));
        String lugar = !acta.optString("lugar", "").isEmpty() ? acta.optString("lugar") : acta.optString("nombre_tienda", "");
        String fecha = acta.optString("fecha_acta", "");
        String horaIni = acta.optString("hora_inicio", "");
        String horaFin = acta.optString("hora_fin", "");
        String asunto = acta.optString("asunto", "");
        String subtipo = acta.optString("subtipo", "");
        JSONObject datos = acta.optJSONObject("datos");
        if (datos == null) datos = new JSONObject();
        JSONObject esq = acta.optJSONObject("esquema");
        if (esq == null) esq = new JSONObject();
        JSONObject tablas = acta.optJSONObject("tablas");
        if (tablas == null) tablas = new JSONObject();
        JSONArray firmas = acta.optJSONArray("firmas");
        if (firmas == null) firmas = new JSONArray();

        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html><head><meta charset='UTF-8'>");
        sb.append("<style>");
        sb.append("body{font-family:Arial,sans-serif;font-size:11.5px;color:#111;margin:16px;}");
        sb.append("table{width:100%;border-collapse:collapse;margin-bottom:10px;}");
        sb.append("th,td{border:1px solid #333;padding:5px 7px;vertical-align:top;}");
        sb.append("th{background:#f1f5f9;text-align:left;font-size:11px;}");
        sb.append(".hdr-title{font-weight:bold;font-size:15px;text-align:center;color:#1F3764;}");
        sb.append(".sec-bar{background:#e2e8f0;font-weight:bold;padding:5px 8px;border:1px solid #333;margin-top:10px;text-align:center;font-size:11.5px;}");
        sb.append(".box-txt{border:1px solid #333;border-top:none;padding:8px;min-height:48px;white-space:pre-wrap;margin-bottom:8px;}");
        sb.append(".sig-img{max-height:56px;max-width:170px;display:block;margin:4px auto;}");
        sb.append(".small{font-size:10px;color:#555;}");
        sb.append("</style></head><body>");

        sb.append("<table><tr>");
        sb.append("<td><div class='hdr-title'>PIZZA AMERICANA - ").append(esc(tituloFormato)).append("</div>");
        sb.append("<div class='small' style='text-align:center;'>").append(esc(codigoFormato)).append("</div></td>");
        sb.append("<td style='width:120px;text-align:center;'><b>").append(esc(numActa)).append("</b><br><span class='small'>")
          .append(esc(acta.optString("estado", ""))).append("</span></td>");
        sb.append("</tr></table>");

        if ("reunion_grupo".equalsIgnoreCase(codigo)) {
            sb.append("<table>");
            sb.append("<tr><th>Tipo de Reunión</th><td>").append(esc(subtipo.isEmpty() ? "-" : subtipo))
              .append("</td><th>Lugar</th><td>").append(esc(lugar)).append("</td></tr>");
            sb.append("<tr><th>Fecha</th><td>").append(esc(fecha))
              .append("</td><th>Hora</th><td>").append(esc(horaIni)).append(horaFin.isEmpty() ? "" : " - " + esc(horaFin)).append("</td></tr>");
            sb.append("<tr><th>Propósito de la reunión</th><td colspan='3'><b>").append(esc(asunto)).append("</b></td></tr>");
            sb.append("</table>");
        } else if ("acompanamiento".equalsIgnoreCase(codigo)) {
            String quien = datos.optString("quien_realiza", acta.optString("nombre_crea", ""));
            String colab = acta.optString("nombre_colaborador", "");
            String cargoColab = datos.optString("cargo_colaborador", acta.optString("cargo_colaborador", ""));
            sb.append("<table>");
            sb.append("<tr><th>Quién realiza</th><td>").append(esc(quien))
              .append("</td><th>Lugar de trabajo</th><td>").append(esc(lugar)).append("</td></tr>");
            sb.append("<tr><th>Nombre del colaborador</th><td>").append(esc(colab))
              .append("</td><th>Cargo</th><td>").append(esc(cargoColab)).append("</td></tr>");
            sb.append("<tr><th>Motivo del acompañamiento</th><td><b>").append(esc(asunto))
              .append("</b></td><th>Fecha / Tipo</th><td>").append(esc(fecha)).append(subtipo.isEmpty() ? "" : " · " + esc(subtipo)).append("</td></tr>");
            sb.append("</table>");
        } else {
            sb.append("<table>");
            sb.append("<tr><th>Asunto</th><td><b>").append(esc(asunto))
              .append("</b></td><th>Fecha</th><td>").append(esc(fecha)).append("</td></tr>");
            sb.append("<tr><th>Lugar / Sede</th><td>").append(esc(lugar))
              .append("</td><th>Elaboró</th><td>").append(esc(acta.optString("nombre_crea", ""))).append("</td></tr>");
            if (!subtipo.isEmpty()) {
                sb.append("<tr><th>Tipo</th><td colspan='3'>").append(esc(subtipo)).append("</td></tr>");
            }
            if (!acta.optString("nombre_colaborador", "").isEmpty()) {
                sb.append("<tr><th>Colaborador</th><td colspan='3'>").append(esc(acta.optString("nombre_colaborador", ""))).append("</td></tr>");
            }
            sb.append("</table>");
        }

        JSONArray esqTablas = esq.optJSONArray("tablas");
        // Tablas antes de texto (asistencia)
        if (esqTablas != null) {
            appendTablesHtml(sb, esqTablas, tablas, true);
        }

        // Secciones de texto
        JSONArray secs = esq.optJSONArray("secciones_texto");
        if (secs != null) {
            for (int i = 0; i < secs.length(); i++) {
                JSONObject s = secs.optJSONObject(i);
                if (s == null) continue;
                String clave = s.optString("clave", "");
                String val = datos.optString(clave, "");
                sb.append("<div class='sec-bar'>").append(esc(s.optString("titulo", ""))).append("</div>");
                sb.append("<div class='box-txt'>");
                if ("textarea_con_fecha".equals(s.optString("tipo"))) {
                    String fSeg = datos.optString(s.optString("clave_fecha", "seguimiento_fecha"), "");
                    if (!fSeg.isEmpty()) {
                        sb.append("<b>Fecha de seguimiento:</b> ").append(esc(fSeg)).append("<br><br>");
                    }
                }
                sb.append(val.isEmpty() ? "<span class='small'>Sin observaciones registradas.</span>" : esc(val));
                sb.append("</div>");
            }
        }

        // Resto de tablas (compromisos / personalizadas)
        if (esqTablas != null) {
            appendTablesHtml(sb, esqTablas, tablas, false);
        }

        // Firmas fijas al pie
        if (firmas.length() > 0) {
            sb.append("<div class='sec-bar'>FIRMAS DE APROBACIÓN / PARTICIPACIÓN</div>");
            sb.append("<table><tr>");
            for (int i = 0; i < firmas.length(); i++) {
                JSONObject f = firmas.optJSONObject(i);
                if (f == null) continue;
                String fImg = f.optString("firma", "");
                sb.append("<td style='text-align:center;width:").append(100 / Math.max(1, firmas.length())).append("%;'>");
                sb.append("<b>").append(esc(f.optString("etiqueta_rol", ""))).append("</b><br>");
                if (!fImg.isEmpty()) {
                    sb.append("<img class='sig-img' src='").append(esc(fImg)).append("'/>");
                } else {
                    sb.append("<div style='height:48px;'></div>");
                }
                sb.append("<div><b>").append(esc(f.optString("nombre_firmante", "-"))).append("</b></div>");
                if (!f.optString("cargo_firmante", "").isEmpty()) {
                    sb.append("<div class='small'>").append(esc(f.optString("cargo_firmante"))).append("</div>");
                }
                if (!f.optString("fecha_firma", "").isEmpty()) {
                    sb.append("<div class='small'>Firmado: ").append(esc(f.optString("fecha_firma"))).append("</div>");
                } else {
                    sb.append("<div class='small'>Pendiente de firma</div>");
                }
                sb.append("</td>");
            }
            sb.append("</tr></table>");
        }

        sb.append("</body></html>");
        return sb.toString();
    }

    private static void appendTablesHtml(StringBuilder sb, JSONArray esqTablas, JSONObject tablas, boolean onlyAsistencia) {
        for (int i = 0; i < esqTablas.length(); i++) {
            JSONObject tDef = esqTablas.optJSONObject(i);
            if (tDef == null) continue;
            String clave = tDef.optString("clave", "");
            boolean isAsis = "asistencia".equals(clave);
            if (onlyAsistencia && !isAsis) continue;
            if (!onlyAsistencia && isAsis) continue;

            JSONArray cols = tDef.optJSONArray("columnas");
            JSONArray filas = tablas.optJSONArray(clave);
            boolean conFirma = tDef.optBoolean("con_firma", false);

            sb.append("<div class='sec-bar'>").append(esc(tDef.optString("titulo", clave))).append("</div>");
            sb.append("<table><thead><tr><th style='width:28px;'>#</th>");
            java.util.List<JSONObject> colsVis = new java.util.ArrayList<>();
            if (cols != null) {
                for (int c = 0; c < cols.length(); c++) {
                    JSONObject col = cols.optJSONObject(c);
                    if (col == null || "empleado_select".equals(col.optString("tipo", ""))) continue;
                    colsVis.add(col);
                    sb.append("<th>").append(esc(col.optString("etiqueta", ""))).append("</th>");
                }
            }
            if (conFirma) sb.append("<th>Firma</th>");
            sb.append("</tr></thead><tbody>");

            if (filas == null || filas.length() == 0) {
                int span = 1 + colsVis.size() + (conFirma ? 1 : 0);
                sb.append("<tr><td colspan='").append(span).append("' style='text-align:center;' class='small'>Sin registros</td></tr>");
            } else {
                for (int r = 0; r < filas.length(); r++) {
                    JSONObject f = filas.optJSONObject(r);
                    JSONObject df = f != null && f.optJSONObject("datos") != null ? f.optJSONObject("datos") : new JSONObject();
                    sb.append("<tr><td>").append(r + 1).append("</td>");
                    for (JSONObject col : colsVis) {
                        String ck = col.optString("clave", "");
                        sb.append("<td>").append(esc(df.optString(ck, ""))).append("</td>");
                    }
                    if (conFirma) {
                        String firma = f != null ? f.optString("firma", "") : "";
                        sb.append("<td style='text-align:center;'>");
                        if (!firma.isEmpty()) {
                            sb.append("<img style='max-height:38px;max-width:120px;' src='").append(esc(firma)).append("'/>");
                        } else {
                            sb.append("<span class='small'>Pendiente</span>");
                        }
                        sb.append("</td>");
                    }
                    sb.append("</tr>");
                }
            }
            sb.append("</tbody></table>");
        }
    }

    private static String esc(String s) {
        if (TextUtils.isEmpty(s)) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
