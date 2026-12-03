package com.example.appoperaciones;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.appoperaciones.Clases.ActasCatalogos;
import com.example.appoperaciones.Clases.ActasUiHelper;
import com.example.appoperaciones.Servicios.ActasApiClient;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Vista previa de un acta digital con visualización de respuestas, tablas, firmas y opción de impresión/PDF.
 */
public class ActaDetalleActivity extends AppCompatActivity {

    public static final String EXTRA_IDACTA = "extra_idacta";

    private int idActa;
    private JSONObject actaActual;
    private ProgressBar pbLoading;
    private LinearLayout container;
    private Button btnEditar, btnImprimir;
    private WebView printWebView;
    private ActivityResultLauncher<Intent> editLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_acta_detalle);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Vista Previa de Acta");
        }

        idActa = getIntent().getIntExtra(EXTRA_IDACTA, 0);
        pbLoading = findViewById(R.id.pb_detalle_loading);
        container = findViewById(R.id.container_detalle_acta);
        btnEditar = findViewById(R.id.btn_detalle_editar);
        btnImprimir = findViewById(R.id.btn_detalle_imprimir);

        editLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        setResult(Activity.RESULT_OK);
                        cargarDetalle();
                    }
                }
        );

        btnEditar.setOnClickListener(v -> {
            if (actaActual == null) return;
            Intent i = new Intent(this, ActaFormularioActivity.class);
            i.putExtra(ActaFormularioActivity.EXTRA_IDACTA, actaActual.optInt("idacta", 0));
            i.putExtra(ActaFormularioActivity.EXTRA_IDTIPOACTA, actaActual.optInt("idtipoacta", 0));
            editLauncher.launch(i);
        });

        btnImprimir.setOnClickListener(v -> imprimirActa());

        if (idActa <= 0) {
            Toast.makeText(this, "Identificador de acta inválido.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        cargarDetalle();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void cargarDetalle() {
        pbLoading.setVisibility(View.VISIBLE);
        container.removeAllViews();
        ActasApiClient.obtenerDetalleActa(idActa, new ActasApiClient.ApiCallback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                pbLoading.setVisibility(View.GONE);
                actaActual = data;
                renderDetalle(data);
            }

            @Override
            public void onError(String message) {
                pbLoading.setVisibility(View.GONE);
                Toast.makeText(ActaDetalleActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void renderDetalle(JSONObject acta) {
        container.removeAllViews();

        String tituloFormato = acta.optString("titulo_formato", acta.optString("tipo_nombre", "Acta"));
        String codFormato = acta.optString("codigo_formato", "");
        String numStr = acta.isNull("numero_acta") ? ("#" + acta.optInt("idacta")) : ("N° " + acta.optInt("numero_acta"));
        String estado = acta.optString("estado", "");

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(acta.optString("tipo_nombre", "Acta") + " " + numStr);
        }

        // Tarjeta de encabezado institucional
        LinearLayout headerCard = createSectionCard(null);
        headerCard.setBackgroundColor(0xFF1F3764);
        TextView tvFmt = new TextView(this);
        tvFmt.setText(tituloFormato);
        tvFmt.setTextColor(0xFFFFFFFF);
        tvFmt.setTextSize(16f);
        tvFmt.setTypeface(null, Typeface.BOLD);
        headerCard.addView(tvFmt);

        TextView tvSubHdr = new TextView(this);
        String meta = numStr + (codFormato.isEmpty() ? "" : " · " + codFormato) + " · Origen: " + acta.optString("origen", "");
        tvSubHdr.setText(meta);
        tvSubHdr.setTextColor(0xFFCBD5E1);
        tvSubHdr.setTextSize(12f);
        tvSubHdr.setPadding(0, dp(4), 0, dp(6));
        headerCard.addView(tvSubHdr);

        TextView tvEst = new TextView(this);
        tvEst.setText("Estado: " + estado);
        tvEst.setTextColor(0xFFFFFFFF);
        tvEst.setTextSize(12f);
        tvEst.setTypeface(null, Typeface.BOLD);
        GradientDrawable estBg = new GradientDrawable();
        estBg.setCornerRadius(dp(6));
        estBg.setColor(ActasUiHelper.estadoColor(estado));
        tvEst.setBackground(estBg);
        tvEst.setPadding(dp(10), dp(4), dp(10), dp(4));
        LinearLayout.LayoutParams estLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headerCard.addView(tvEst, estLp);

        // Tarjeta de datos generales
        JSONObject datos = acta.optJSONObject("datos");
        if (datos == null) datos = new JSONObject();
        JSONObject esq = acta.optJSONObject("esquema");
        if (esq == null) esq = new JSONObject();

        LinearLayout infoCard = createSectionCard("INFORMACIÓN GENERAL");
        addFieldRow(infoCard, esq.optString("etiqueta_asunto", "Asunto / Propósito"), acta.optString("asunto", "-"));
        if (!acta.optString("subtipo", "").isEmpty()) {
            addFieldRow(infoCard, esq.optString("etiqueta_subtipo", "Tipo"), acta.optString("subtipo", ""));
        }
        String fechaHora = acta.optString("fecha_acta", "");
        String hi = acta.optString("hora_inicio", "");
        String hf = acta.optString("hora_fin", "");
        if (!hi.isEmpty()) fechaHora += " (" + hi + (hf.isEmpty() ? "" : " - " + hf) + ")";
        addFieldRow(infoCard, "Fecha / Horario", fechaHora);

        String lugar = !acta.optString("lugar", "").isEmpty() ? acta.optString("lugar") : acta.optString("nombre_tienda", "-");
        addFieldRow(infoCard, "Sede / Lugar", lugar);

        String quien = datos.optString("quien_realiza", acta.optString("nombre_crea", "Sistema"));
        addFieldRow(infoCard, esq.optString("etiqueta_quien_realiza", "Quién realiza / Elaboró"), quien);

        if (!acta.optString("nombre_colaborador", "").isEmpty()) {
            String colab = acta.optString("nombre_colaborador");
            String cargoC = datos.optString("cargo_colaborador", acta.optString("cargo_colaborador", ""));
            addFieldRow(infoCard, esq.optString("etiqueta_colaborador", "Colaborador"),
                    cargoC.isEmpty() ? colab : (colab + " (" + cargoC + ")"));
        }

        // Tablas antes de texto (asistencia)
        JSONObject tablas = acta.optJSONObject("tablas");
        if (tablas == null) tablas = new JSONObject();
        JSONArray esqTablas = esq.optJSONArray("tablas");
        renderTablesGroup(esqTablas, tablas, true);

        // Secciones de texto
        JSONArray secs = esq.optJSONArray("secciones_texto");
        if (secs != null) {
            for (int i = 0; i < secs.length(); i++) {
                JSONObject s = secs.optJSONObject(i);
                if (s == null) continue;
                LinearLayout secCard = createSectionCard(s.optString("titulo", ""));
                if ("textarea_con_fecha".equals(s.optString("tipo"))) {
                    String fSeg = datos.optString(s.optString("clave_fecha", "seguimiento_fecha"), "");
                    if (!fSeg.isEmpty()) {
                        addFieldRow(secCard, "Fecha de seguimiento", fSeg);
                    }
                }
                TextView tvBody = new TextView(this);
                String val = datos.optString(s.optString("clave", ""), "");
                tvBody.setText(val.isEmpty() ? "Sin información registrada." : val);
                tvBody.setTextSize(13.5f);
                tvBody.setTextColor(val.isEmpty() ? 0xFF94A3B8 : 0xFF1E293B);
                secCard.addView(tvBody);
            }
        }

        // Tablas al final (compromisos / personalizadas)
        renderTablesGroup(esqTablas, tablas, false);

        // Firmas fijas al pie
        JSONArray firmas = acta.optJSONArray("firmas");
        if (firmas != null && firmas.length() > 0) {
            LinearLayout fSection = createSectionCard("FIRMAS DE APROBACIÓN / PARTICIPACIÓN");
            for (int i = 0; i < firmas.length(); i++) {
                JSONObject f = firmas.optJSONObject(i);
                if (f == null) continue;
                LinearLayout box = new LinearLayout(this);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setBackgroundResource(R.drawable.bg_signature_box);
                box.setPadding(dp(10), dp(10), dp(10), dp(10));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(10);
                fSection.addView(box, lp);

                TextView tvRol = new TextView(this);
                tvRol.setText(f.optString("etiqueta_rol", "Firma"));
                tvRol.setTextSize(13f);
                tvRol.setTypeface(null, Typeface.BOLD);
                tvRol.setTextColor(0xFF1F3764);
                box.addView(tvRol);

                String nom = f.optString("nombre_firmante", "");
                String car = f.optString("cargo_firmante", "");
                if (!nom.isEmpty()) {
                    TextView tvNom = new TextView(this);
                    tvNom.setText(car.isEmpty() ? nom : (nom + " · " + car));
                    tvNom.setTextSize(12.5f);
                    tvNom.setTextColor(0xFF334155);
                    box.addView(tvNom);
                }

                String firmaStr = f.optString("firma", "");
                Bitmap bmp = ActasCatalogos.decodeSignatureBitmap(firmaStr);
                if (bmp != null) {
                    ImageView iv = new ImageView(this);
                    iv.setImageBitmap(bmp);
                    iv.setAdjustViewBounds(true);
                    iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dp(100));
                    ivLp.topMargin = dp(6);
                    ivLp.bottomMargin = dp(4);
                    box.addView(iv, ivLp);

                    TextView tvFec = new TextView(this);
                    tvFec.setText("Firmado: " + f.optString("fecha_firma", "Registrada"));
                    tvFec.setTextSize(11f);
                    tvFec.setTextColor(0xFF0F766E);
                    tvFec.setGravity(Gravity.CENTER_HORIZONTAL);
                    box.addView(tvFec);
                } else {
                    TextView tvPend = new TextView(this);
                    tvPend.setText("Pendiente de firma");
                    tvPend.setTextSize(12f);
                    tvPend.setTextColor(0xFF94A3B8);
                    tvPend.setPadding(0, dp(8), 0, dp(4));
                    tvPend.setGravity(Gravity.CENTER_HORIZONTAL);
                    box.addView(tvPend);
                }
            }
        }
    }

    private void renderTablesGroup(JSONArray esqTablas, JSONObject tablas, boolean onlyAsistencia) {
        if (esqTablas == null) return;
        for (int i = 0; i < esqTablas.length(); i++) {
            JSONObject tDef = esqTablas.optJSONObject(i);
            if (tDef == null) continue;
            String clave = tDef.optString("clave", "");
            boolean isAsis = "asistencia".equals(clave);
            if (onlyAsistencia && !isAsis) continue;
            if (!onlyAsistencia && isAsis) continue;

            LinearLayout secCard = createSectionCard(tDef.optString("titulo", clave));
            JSONArray cols = tDef.optJSONArray("columnas");
            JSONArray filas = tablas.optJSONArray(clave);
            boolean conFirma = tDef.optBoolean("con_firma", false);

            if (filas == null || filas.length() == 0) {
                TextView empty = new TextView(this);
                empty.setText("Sin registros.");
                empty.setTextColor(0xFF94A3B8);
                empty.setTextSize(12.5f);
                secCard.addView(empty);
                continue;
            }

            for (int r = 0; r < filas.length(); r++) {
                JSONObject f = filas.optJSONObject(r);
                JSONObject df = f != null && f.optJSONObject("datos") != null ? f.optJSONObject("datos") : new JSONObject();

                LinearLayout rowBox = new LinearLayout(this);
                rowBox.setOrientation(LinearLayout.VERTICAL);
                rowBox.setBackgroundColor(0xFFF8FAFC);
                rowBox.setPadding(dp(10), dp(8), dp(10), dp(8));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = dp(8);
                secCard.addView(rowBox, rlp);

                TextView tvIdx = new TextView(this);
                tvIdx.setText("Registro #" + (r + 1));
                tvIdx.setTextSize(11.5f);
                tvIdx.setTypeface(null, Typeface.BOLD);
                tvIdx.setTextColor(0xFF475569);
                rowBox.addView(tvIdx);

                if (cols != null) {
                    for (int c = 0; c < cols.length(); c++) {
                        JSONObject col = cols.optJSONObject(c);
                        if (col == null || "empleado_select".equals(col.optString("tipo", ""))) continue;
                        String ck = col.optString("clave", "");
                        String val = df.optString(ck, "");
                        addFieldRow(rowBox, col.optString("etiqueta", ""), val.isEmpty() ? "-" : val);
                    }
                }

                JSONArray histCumpl = df.optJSONArray("historial_cumplimiento");
                if (histCumpl != null && histCumpl.length() > 0) {
                    StringBuilder histSb = new StringBuilder();
                    for (int h = 0; h < histCumpl.length(); h++) {
                        JSONObject ho = histCumpl.optJSONObject(h);
                        if (ho == null) continue;
                        if (h > 0) histSb.append("\n");
                        histSb.append("• ").append(ho.optString("estado", ""))
                              .append(" (").append(ho.optString("fecha", "")).append(")");
                        if (!ho.optString("usuario", "").isEmpty()) {
                            histSb.append(" · ").append(ho.optString("usuario"));
                        }
                    }
                    TextView tvHist = new TextView(this);
                    tvHist.setText("Historial de estados:\n" + histSb);
                    tvHist.setTextSize(11.5f);
                    tvHist.setTextColor(0xFF475569);
                    tvHist.setPadding(0, dp(4), 0, dp(2));
                    rowBox.addView(tvHist);
                }

                if (conFirma) {
                    Bitmap bmp = ActasCatalogos.decodeSignatureBitmap(f != null ? f.optString("firma", "") : "");
                    if (bmp != null) {
                        ImageView iv = new ImageView(this);
                        iv.setImageBitmap(bmp);
                        iv.setAdjustViewBounds(true);
                        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                        LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, dp(72));
                        ivLp.topMargin = dp(4);
                        rowBox.addView(iv, ivLp);
                    } else {
                        addFieldRow(rowBox, "Firma", "Pendiente");
                    }
                }
            }
        }
    }

    private LinearLayout createSectionCard(String title) {
        CardView card = new CardView(this);
        card.setRadius(dp(10));
        card.setCardElevation(dp(2));
        card.setUseCompatPadding(true);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = dp(10);
        container.addView(card, clp);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(12), dp(12), dp(12), dp(12));
        inner.setBackgroundColor(0xFFFFFFFF);
        card.addView(inner);

        if (title != null && !title.isEmpty()) {
            TextView tvTitle = new TextView(this);
            tvTitle.setText(title);
            tvTitle.setTextSize(13f);
            tvTitle.setTypeface(null, Typeface.BOLD);
            tvTitle.setTextColor(0xFF1F3764);
            tvTitle.setPadding(0, 0, 0, dp(6));
            inner.addView(tvTitle);
        }
        return inner;
    }

    private void addFieldRow(LinearLayout parent, String label, String value) {
        TextView tv = new TextView(this);
        tv.setText(label + ": " + (value != null ? value : "-"));
        tv.setTextSize(12.5f);
        tv.setTextColor(0xFF1E293B);
        tv.setPadding(0, dp(2), 0, dp(2));
        parent.addView(tv);
    }

    private void imprimirActa() {
        if (actaActual == null) return;
        String html = ActasUiHelper.buildPrintableHtml(actaActual);

        printWebView = new WebView(this);
        printWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                PrintManager printManager = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                if (printManager == null) {
                    Toast.makeText(ActaDetalleActivity.this, "Servicio de impresión no disponible.", Toast.LENGTH_SHORT).show();
                    return;
                }
                String jobName = "Acta_" + actaActual.optInt("idacta", 0);
                PrintDocumentAdapter adapter = view.createPrintDocumentAdapter(jobName);
                printManager.print(jobName, adapter, new PrintAttributes.Builder().build());
            }
        });
        printWebView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    private int dp(int val) {
        return ActasUiHelper.dp(this, val);
    }
}
