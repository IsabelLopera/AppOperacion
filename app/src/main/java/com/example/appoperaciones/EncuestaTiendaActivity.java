package com.example.appoperaciones;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.Adapter;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.example.appoperaciones.Adaptadores.RecyclerEncuestaTienda;
import com.example.appoperaciones.Clases.SignatureView;
import com.example.appoperaciones.Servicios.InsertarDetalleEncuestaTiendasAPP;
import com.example.appoperaciones.Servicios.InsertarEncabezadoEncuestaTiendasAPP;
import com.example.appoperaciones.Servicios.ObtenerEmpleadosTiendaAPP;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import org.jetbrains.annotations.NotNull;
import org.json.JSONException;
import org.json.JSONObject;

import java.lang.reflect.Type;
import java.sql.SQLTransactionRollbackException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Comparator;
import java.util.concurrent.ExecutionException;

public class EncuestaTiendaActivity extends AppCompatActivity {
    private Type type = new TypeToken<ArrayList<JsonObject>>(){}.getType();
    ArrayList<JsonObject> datos = new ArrayList<>();
    RecyclerView recyclerView;
    NestedScrollView nestedScrollView;
    private RecyclerEncuestaTienda recyclerEncuestaTienda;
    Button enviarEncuestas;
    LinearLayout layoutTotal;
    TextView tvTotalPorcentaje, tvRangoCumplimiento;
    AutoCompleteTextView etNombreRecibe;
    EditText etCargoRecibe, etMedidasCorrectivas;
    View cardFirmaRecibe, cardFirmaInspector;
    android.widget.ImageView ivFirmaRecibePreview, ivFirmaInspectorPreview;
    TextView tvFirmaRecibeEmpty, tvFirmaInspectorEmpty;
    Button btnFirmarRecibe, btnFirmarInspector, btnLimpiarFirma, btnLimpiarFirmaInspector;
    String firmaRecibeBase64 = "";
    String firmaInspectorBase64 = "";
    double currentTotalScore = 0.0;
    String currentRango = "BAJO";
    String idtienda;
    String idempleado;
    String idencuesta;
    boolean is_observ;
    ArrayList<JSONObject> ListElement = new ArrayList<>();
    private boolean encuestaEnviada = false;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_encuesta_tienda);
        nestedScrollView = findViewById(R.id.nested_scroll_view);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        String data_json = getIntent().getStringExtra("datos");
        String nom_tienda = getIntent().getStringExtra("nom_tienda");
        is_observ = getIntent().getBooleanExtra("is_observ",false);
        idtienda = getIntent().getStringExtra("idtienda");
        idempleado = getIntent().getStringExtra("idempleado");
        idencuesta = getIntent().getStringExtra("idencuesta");
        if ("13".equals(idencuesta)) {
            getSupportActionBar().setTitle("Inspección de Seguridad Alimentaria");
        }

        datos = new Gson().fromJson(data_json, type);
        Collections.sort(datos, new Comparator<JsonObject>() {
            @Override
            public int compare(JsonObject obj1, JsonObject obj2) {
                int clave1 = obj1.get("orden").getAsInt();
                int clave2 = obj2.get("orden").getAsInt();

                // Comparar los valores numéricos de "clave" y devolver el resultado de la comparación
                return Integer.compare(clave1, clave2);
            }
        });

        ArrayList<JSONObject> datosJSONObject = new ArrayList<>();
        SharedPreferences draftPrefs = getSharedPreferences("draft_encuestas", MODE_PRIVATE);
        String draftKey = getDraftKey();

        long draftTime = draftPrefs.getLong(draftKey + "_timestamp", 0L);
        long seisHorasMs = 6L * 60L * 60L * 1000L;
        boolean borradorValido = (draftTime > 0L) && ((System.currentTimeMillis() - draftTime) < seisHorasMs);

        String savedJson = null;
        if (savedInstanceState != null && savedInstanceState.containsKey("saved_lista")) {
            savedJson = savedInstanceState.getString("saved_lista");
        } else if (borradorValido && draftPrefs.contains(draftKey)) {
            savedJson = draftPrefs.getString(draftKey, null);
        } else if (!borradorValido && draftPrefs.contains(draftKey)) {
            limpiarBorrador();
        }

        if (savedJson != null && !savedJson.isEmpty()) {
            try {
                org.json.JSONArray savedArray = new org.json.JSONArray(savedJson);
                for (int i = 0; i < savedArray.length(); i++) {
                    datosJSONObject.add(savedArray.getJSONObject(i));
                }
            } catch (JSONException e) {
                e.printStackTrace();
                savedJson = null;
                datosJSONObject.clear();
            }
        }

        if (savedJson == null || datosJSONObject.isEmpty()) {
            try {
                for (JsonObject jsonObject : datos) {
                    JSONObject J = new JSONObject(jsonObject.toString());
                    J.put("noaplica",false);
                    String tiporespuesta = J.optString("tiporespuesta", "");
                    if (tiporespuesta.equals("VNDA")) {
                        double vDefecto = J.optDouble("valordefecto", 1.0);
                        double vFinal = J.optDouble("valorfinal", 1.0);
                        double vEscala = J.optDouble("valorescala", 1.0);
                        double vInicial = J.optDouble("valorinicial", 0.0);
                        int numOpciones = (int) Math.round((vFinal - vInicial) / (vEscala > 0 ? vEscala : 1.0)) + 1;
                        boolean reqObs = (numOpciones <= 2) ? (vDefecto < vFinal) : (vDefecto < (vInicial + vFinal) / 2.0);
                        J.put("isobs", reqObs);
                    } else {
                        J.put("isobs", is_observ);
                    }
                    J.put("observacionadi","");
                    J.put("observacion","");
                    datosJSONObject.add(J);
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        recyclerView = findViewById(R.id.recyclerview);
        enviarEncuestas = findViewById(R.id.enviarEncuesta);
        layoutTotal = findViewById(R.id.layout_total);
        tvTotalPorcentaje = findViewById(R.id.tv_total_porcentaje);
        tvRangoCumplimiento = findViewById(R.id.tv_rango_cumplimiento);
        etNombreRecibe = findViewById(R.id.et_nombre_recibe);
        etCargoRecibe = findViewById(R.id.et_cargo_recibe);
        etMedidasCorrectivas = findViewById(R.id.et_medidas_correctivas);
        cardFirmaRecibe = findViewById(R.id.card_firma_recibe);
        cardFirmaInspector = findViewById(R.id.card_firma_inspector);
        ivFirmaRecibePreview = findViewById(R.id.iv_firma_recibe_preview);
        ivFirmaInspectorPreview = findViewById(R.id.iv_firma_inspector_preview);
        tvFirmaRecibeEmpty = findViewById(R.id.tv_firma_recibe_empty);
        tvFirmaInspectorEmpty = findViewById(R.id.tv_firma_inspector_empty);
        btnFirmarRecibe = findViewById(R.id.btn_firmar_recibe);
        btnFirmarInspector = findViewById(R.id.btn_firmar_inspector);
        btnLimpiarFirma = findViewById(R.id.btn_limpiar_firma);
        btnLimpiarFirmaInspector = findViewById(R.id.btn_limpiar_firma_inspector);

        if (savedInstanceState != null) {
            firmaRecibeBase64 = savedInstanceState.getString("saved_firma_recibe", "");
            firmaInspectorBase64 = savedInstanceState.getString("saved_firma_inspector", "");
        }

        String savedNombreRecibe = null;
        String savedCargoRecibe = null;
        String savedMedidas = null;

        if (savedInstanceState != null) {
            savedNombreRecibe = savedInstanceState.getString("saved_nombre_recibe", null);
            savedCargoRecibe = savedInstanceState.getString("saved_cargo_recibe", null);
            savedMedidas = savedInstanceState.getString("saved_medidas_correctivas", null);
        } else if (borradorValido && draftPrefs.contains(draftKey + "_nombre")) {
            savedNombreRecibe = draftPrefs.getString(draftKey + "_nombre", null);
            savedCargoRecibe = draftPrefs.getString(draftKey + "_cargo", null);
            savedMedidas = draftPrefs.getString(draftKey + "_medidas", null);
        }

        if (savedNombreRecibe != null && etNombreRecibe != null) {
            etNombreRecibe.setText(savedNombreRecibe);
        } else if (etNombreRecibe != null) {
            etNombreRecibe.setText("");
        }
        if (savedCargoRecibe != null && etCargoRecibe != null) {
            etCargoRecibe.setText(savedCargoRecibe);
        } else if (etCargoRecibe != null) {
            etCargoRecibe.setText("");
        }
        if (savedMedidas != null && etMedidasCorrectivas != null) {
            etMedidasCorrectivas.setText(savedMedidas);
        } else if (etMedidasCorrectivas != null) {
            etMedidasCorrectivas.setText("");
        }
        actualizarPreviewFirma(true);
        actualizarPreviewFirma(false);

        if (etNombreRecibe != null) {
            etNombreRecibe.setThreshold(1);
            etNombreRecibe.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                    String seleccion = (String) parent.getItemAtPosition(position);
                    if (seleccion != null) {
                        if (seleccion.contains(" - ")) {
                            String[] partes = seleccion.split(" - ", 2);
                            etNombreRecibe.setText(partes[0].trim(), false);
                            etNombreRecibe.setSelection(partes[0].trim().length());
                            if (etCargoRecibe != null) {
                                etCargoRecibe.setText(partes[1].trim());
                            }
                        } else {
                            etNombreRecibe.setText(seleccion, false);
                            etNombreRecibe.setSelection(seleccion.length());
                        }
                    }
                }
            });
            etNombreRecibe.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (etNombreRecibe.getAdapter() != null && etNombreRecibe.getText().toString().isEmpty()) {
                        etNombreRecibe.showDropDown();
                    }
                }
            });
        }

        if (idtienda != null && !idtienda.isEmpty()) {
            cargarEmpleadosTienda(idtienda);
        }

        View.OnClickListener abrirRecibe = v -> com.example.appoperaciones.Clases.ActasUiHelper.showSignatureDialog(
                EncuestaTiendaActivity.this,
                "Firma de quien recibe la visita",
                dataUri -> {
                    firmaRecibeBase64 = extraerBase64Puro(dataUri);
                    actualizarPreviewFirma(true);
                }
        );
        if (btnFirmarRecibe != null) btnFirmarRecibe.setOnClickListener(abrirRecibe);
        if (cardFirmaRecibe != null) cardFirmaRecibe.setOnClickListener(abrirRecibe);

        View.OnClickListener abrirInspector = v -> com.example.appoperaciones.Clases.ActasUiHelper.showSignatureDialog(
                EncuestaTiendaActivity.this,
                "Firma de quien realiza la inspección",
                dataUri -> {
                    firmaInspectorBase64 = extraerBase64Puro(dataUri);
                    actualizarPreviewFirma(false);
                }
        );
        if (btnFirmarInspector != null) btnFirmarInspector.setOnClickListener(abrirInspector);
        if (cardFirmaInspector != null) cardFirmaInspector.setOnClickListener(abrirInspector);

        if (btnLimpiarFirma != null) {
            btnLimpiarFirma.setOnClickListener(v -> {
                firmaRecibeBase64 = "";
                actualizarPreviewFirma(true);
            });
        }

        if (btnLimpiarFirmaInspector != null) {
            btnLimpiarFirmaInspector.setOnClickListener(v -> {
                firmaInspectorBase64 = "";
                actualizarPreviewFirma(false);
            });
        }

        TextView nombre_tienda = findViewById(R.id.nombre_tienda);
        nombre_tienda.setText(nom_tienda);
        recyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        recyclerView.setItemAnimator(new DefaultItemAnimator());
       // recyclerView.setHasFixedSize(true);
        recyclerEncuestaTienda = new RecyclerEncuestaTienda(datosJSONObject, this);
        recyclerEncuestaTienda.setOnRespuestaChangeListener(new RecyclerEncuestaTienda.OnRespuestaChangeListener() {
            @Override
            public void onRespuestaChanged() {
                calcularTotalYRango();
                guardarBorrador();
            }
        });
        recyclerView.setAdapter(recyclerEncuestaTienda);

        calcularTotalYRango();

        enviarEncuestas.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (obtenerPosicion() != -1) {
                    return;
                }

                String nombreRecibe = etNombreRecibe != null ? etNombreRecibe.getText().toString().trim() : "";
                if (nombreRecibe.isEmpty()) {
                    Toast.makeText(view.getContext(), "Por favor ingrese el nombre de quien recibe la visita.", Toast.LENGTH_SHORT).show();
                    if (etNombreRecibe != null) {
                        etNombreRecibe.setError("Ingrese el nombre de quien recibe");
                        etNombreRecibe.requestFocus();
                        scrollToView(etNombreRecibe);
                    }
                    return;
                }

                if (firmaRecibeBase64 == null || firmaRecibeBase64.isEmpty()) {
                    Toast.makeText(view.getContext(), "Por favor capture la firma de quien recibe la visita.", Toast.LENGTH_SHORT).show();
                    scrollToView(cardFirmaRecibe);
                    return;
                }

                if (firmaInspectorBase64 == null || firmaInspectorBase64.isEmpty()) {
                    Toast.makeText(view.getContext(), "Por favor capture la firma de quien realiza la inspección.", Toast.LENGTH_SHORT).show();
                    scrollToView(cardFirmaInspector);
                    return;
                }

                AlertDialog.Builder builder = new AlertDialog.Builder(view.getContext());
                builder.setTitle("¿Estas seguro de enviar la encuesta?");
                if (layoutTotal != null && layoutTotal.getVisibility() == View.VISIBLE) {
                    builder.setMessage("Calificación: " + currentTotalScore + "%\nRango: " + currentRango);
                }
                builder.setPositiveButton("Aceptar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {
                        InsertarEncabezadoEncuestaTiendas();
                        dialogInterface.dismiss();
                    }
                });
                builder.setNegativeButton("Cancelar", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialogInterface, int i) {

                    }
                });
                builder.show();
            }
        });
    }

    public void calcularTotalYRango() {
        if (recyclerEncuestaTienda == null || recyclerEncuestaTienda.getLista() == null) return;
        double totalPorcentaje = 0.0;
        boolean tienePorcentajes = false;

        for (JSONObject item : recyclerEncuestaTienda.getLista()) {
            if (item.has("porcentaje") && item.has("tiporespuesta")) {
                try {
                    String tipo = item.getString("tiporespuesta");
                    if (tipo.equals("VNDA")) {
                        double porcentaje = item.optDouble("porcentaje", 0);
                        if (porcentaje > 0) {
                            tienePorcentajes = true;
                            boolean noaplica = item.optBoolean("noaplica", false);
                            if (!noaplica) {
                                double valor = item.optDouble("valordefecto", 0);
                                if (valor == 1.0) {
                                    totalPorcentaje += porcentaje;
                                }
                            }
                        }
                    }
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
        }

        if (tienePorcentajes && layoutTotal != null) {
            layoutTotal.setVisibility(View.VISIBLE);
            double totalRedondeado = Math.round(totalPorcentaje * 10.0) / 10.0;
            currentTotalScore = totalRedondeado;

            if (totalRedondeado <= 60.0) {
                currentRango = "BAJO";
                tvRangoCumplimiento.setText("Rango: BAJO");
                tvRangoCumplimiento.setTextColor(Color.parseColor("#D32F2F"));
            } else if (totalRedondeado <= 89.0) {
                currentRango = "MEDIO";
                tvRangoCumplimiento.setText("Rango: MEDIO");
                tvRangoCumplimiento.setTextColor(Color.parseColor("#F57C00"));
            } else {
                currentRango = "ALTO";
                tvRangoCumplimiento.setText("Rango: ALTO");
                tvRangoCumplimiento.setTextColor(Color.parseColor("#388E3C"));
            }
            tvTotalPorcentaje.setText("Total: " + totalRedondeado + "%");
        } else if (layoutTotal != null) {
            layoutTotal.setVisibility(View.GONE);
        }
    }


    @Override
    protected void onPause() {
        super.onPause();
        if (!encuestaEnviada && !isFinishing()) {
            guardarBorrador();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (recyclerEncuestaTienda != null && recyclerEncuestaTienda.getLista() != null) {
            outState.putString("saved_lista", recyclerEncuestaTienda.getLista().toString());
        }
        if (etNombreRecibe != null) {
            outState.putString("saved_nombre_recibe", etNombreRecibe.getText().toString());
        }
        if (etCargoRecibe != null) {
            outState.putString("saved_cargo_recibe", etCargoRecibe.getText().toString());
        }
        if (etMedidasCorrectivas != null) {
            outState.putString("saved_medidas_correctivas", etMedidasCorrectivas.getText().toString());
        }
        outState.putString("saved_firma_recibe", firmaRecibeBase64 != null ? firmaRecibeBase64 : "");
        outState.putString("saved_firma_inspector", firmaInspectorBase64 != null ? firmaInspectorBase64 : "");
    }

    private String extraerBase64Puro(String dataUri) {
        if (dataUri == null) return "";
        int idx = dataUri.indexOf(',');
        return idx >= 0 ? dataUri.substring(idx + 1) : dataUri;
    }

    private void actualizarPreviewFirma(boolean esRecibe) {
        String b64 = esRecibe ? firmaRecibeBase64 : firmaInspectorBase64;
        android.widget.ImageView iv = esRecibe ? ivFirmaRecibePreview : ivFirmaInspectorPreview;
        TextView tvEmpty = esRecibe ? tvFirmaRecibeEmpty : tvFirmaInspectorEmpty;
        Button btnLimpiar = esRecibe ? btnLimpiarFirma : btnLimpiarFirmaInspector;

        if (b64 != null && !b64.isEmpty()) {
            try {
                byte[] decoded = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
                android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
                if (bmp != null && iv != null) {
                    iv.setImageBitmap(bmp);
                    iv.setVisibility(View.VISIBLE);
                    if (tvEmpty != null) tvEmpty.setVisibility(View.GONE);
                    if (btnLimpiar != null) btnLimpiar.setVisibility(View.VISIBLE);
                    return;
                }
            } catch (Exception ignored) {}
        }
        if (iv != null) {
            iv.setImageDrawable(null);
            iv.setVisibility(View.GONE);
        }
        if (tvEmpty != null) tvEmpty.setVisibility(View.VISIBLE);
        if (btnLimpiar != null) btnLimpiar.setVisibility(View.GONE);
    }

    private String getDraftKey() {
        String enc = (idencuesta != null) ? idencuesta.trim() : "0";
        String tie = (idtienda != null) ? idtienda.trim() : "0";
        return "draft_" + enc + "_" + tie;
    }

    private void guardarBorrador() {
        if (encuestaEnviada || isFinishing()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed()) return;
        if (idencuesta == null || idtienda == null) return;
        if (recyclerEncuestaTienda == null || recyclerEncuestaTienda.getLista() == null) return;
        try {
            SharedPreferences draftPrefs = getSharedPreferences("draft_encuestas", MODE_PRIVATE);
            String draftKey = getDraftKey();
            SharedPreferences.Editor editor = draftPrefs.edit();
            editor.putString(draftKey, recyclerEncuestaTienda.getLista().toString());
            editor.putLong(draftKey + "_timestamp", System.currentTimeMillis());
            if (etNombreRecibe != null) {
                editor.putString(draftKey + "_nombre", etNombreRecibe.getText().toString());
            }
            if (etCargoRecibe != null) {
                editor.putString(draftKey + "_cargo", etCargoRecibe.getText().toString());
            }
            if (etMedidasCorrectivas != null) {
                editor.putString(draftKey + "_medidas", etMedidasCorrectivas.getText().toString());
            }
            editor.commit();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void limpiarBorrador() {
        try {
            SharedPreferences draftPrefs = getSharedPreferences("draft_encuestas", MODE_PRIVATE);
            String draftKey = getDraftKey();
            draftPrefs.edit()
                    .remove(draftKey)
                    .remove(draftKey + "_timestamp")
                    .remove(draftKey + "_nombre")
                    .remove(draftKey + "_cargo")
                    .remove(draftKey + "_medidas")
                    .commit();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NotNull MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                if (!encuestaEnviada && !isFinishing()) {
                    guardarBorrador();
                }
                finish();
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onBackPressed() {
        if (!encuestaEnviada && !isFinishing()) {
            guardarBorrador();
        }
        super.onBackPressed();
    }


    public int obtenerPosicion() {
        ArrayList<JSONObject> list = new ArrayList<>();
        try {
            for (int i = 0; i < recyclerEncuestaTienda.getLista().size(); i++) {
                JSONObject element = recyclerEncuestaTienda.getLista().get(i);

                boolean isobs = element.optBoolean("isobs", false);
                String tiporespuesta = element.optString("tiporespuesta", "");
                String obs = element.optString("observacion", "");
                String obs_adi = element.optString("observacionadi", "");
                boolean noaplica = element.optBoolean("noaplica", false);
                String descripcion = element.optString("descripcion", "");

                if (noaplica) {
                    element.put("valordefecto", -1);
                    element.put("isobs", false);
                } else {
                    if (isobs) {
                        if (obs_adi.trim().isEmpty()) {
                            dirigirACampoFaltante(i, descripcion, "Por favor complete la observación requerida para este ítem.");
                            return i;
                        }
                    } else {
                        element.put("observacionadi", "");
                    }

                    if (tiporespuesta.equals("EDITXT")) {
                        if (obs.trim().isEmpty()) {
                            dirigirACampoFaltante(i, descripcion, "Por favor complete este campo requerido.");
                            return i;
                        }
                    }
                }

                list.add(element);
            }

            ListElement = list;

        } catch (JSONException e) {
            e.printStackTrace();
        }

        return -1;
    }

    private void dirigirACampoFaltante(final int pos, final String descripcion, final String mensaje) {
        Toast.makeText(getApplicationContext(), mensaje + "\n(" + descripcion + ")", Toast.LENGTH_LONG).show();

        if (nestedScrollView == null) return;

        recyclerView.scrollToPosition(pos);

        recyclerView.postDelayed(new Runnable() {
            @Override
            public void run() {
                View targetView = null;
                RecyclerView.ViewHolder vh = recyclerView.findViewHolderForAdapterPosition(pos);
                if (vh != null && vh.itemView != null) {
                    targetView = vh.itemView;
                } else if (recyclerView.getLayoutManager() != null) {
                    targetView = recyclerView.getLayoutManager().findViewByPosition(pos);
                }

                if (targetView != null) {
                    int scrollY = targetView.getTop() + recyclerView.getTop();
                    nestedScrollView.smoothScrollTo(0, Math.max(0, scrollY - 60));

                    View observacionadi = targetView.findViewById(R.id.observacionadi);
                    View ediText = targetView.findViewById(R.id.ediText);

                    if (observacionadi != null && observacionadi.getVisibility() == View.VISIBLE) {
                        observacionadi.requestFocus();
                        if (observacionadi instanceof EditText) {
                            ((EditText) observacionadi).setError(mensaje);
                        }
                    } else if (ediText != null && ediText.getVisibility() == View.VISIBLE) {
                        ediText.requestFocus();
                        if (ediText instanceof EditText) {
                            ((EditText) ediText).setError(mensaje);
                        }
                    } else {
                        targetView.requestFocus();
                    }
                } else {
                    int totalCount = recyclerEncuestaTienda != null ? recyclerEncuestaTienda.getItemCount() : 1;
                    int scrollY = recyclerView.getTop() + (recyclerView.getHeight() * pos) / Math.max(1, totalCount);
                    nestedScrollView.smoothScrollTo(0, Math.max(0, scrollY - 60));
                }
            }
        }, 150);
    }

    private void scrollToView(View target) {
        if (target == null || nestedScrollView == null) return;
        int scrollY = target.getTop();
        View parent = (View) target.getParent();
        while (parent != null && parent != nestedScrollView) {
            scrollY += parent.getTop();
            if (parent.getParent() instanceof View) {
                parent = (View) parent.getParent();
            } else {
                break;
            }
        }
        nestedScrollView.smoothScrollTo(0, Math.max(0, scrollY - 60));
    }

    public void InsertarEncabezadoEncuestaTiendas() {
        Dialog dialog = new Dialog(this, R.style.CustomAlertDialog);
        dialog.setContentView(R.layout.custom_dialog);
        dialog.setCancelable(false);
        dialog.show();

        InsertarEncabezadoEncuestaTiendasAPP service = new InsertarEncabezadoEncuestaTiendasAPP(this);
        service.setAsyncTaskListener(result -> {
            if (result != null && !result.contains("Error en servicio")) {
                try {
                    JSONObject jsonObject = new JSONObject(result);
                    if (!jsonObject.has("idempleadoencuesta")) {
                        if (dialog.isShowing()) dialog.dismiss();
                        mostrarDialogoError("No se recibió confirmación del identificador de la encuesta: " + result);
                        return;
                    }
                    String idempleadoencuesta = jsonObject.getString("idempleadoencuesta");

                    // Recorrer la lista de elementos
                    for (JSONObject item : ListElement) {
                        String valorseleccionado = "";
                        double valor = item.getDouble("valordefecto");
                        String observacion = item.optString("observacion", "");

                        if (observacion.isEmpty()) {
                            if (valor == Math.floor(valor)) {
                                valorseleccionado = String.valueOf((int) valor);
                            } else {
                                valorseleccionado = String.valueOf(valor);
                            }
                        } else {
                            valorseleccionado = observacion;
                        }

                        item.put("valor", valorseleccionado);
                        item.put("idempleadoencuesta", idempleadoencuesta);
                    }

                    InsertarDetalleEncuestaTiendasAPP service2 = new InsertarDetalleEncuestaTiendasAPP(getApplicationContext());
                    service2.setAsyncTaskListener(new AsyncTaskListener() {
                        @Override
                        public void datos(boolean exito, String mensaje) {
                            if (dialog.isShowing()) {
                                dialog.dismiss();
                            }
                            if (exito) {
                                // Éxito validado directamente de la respuesta del servidor
                                encuestaEnviada = true;
                                limpiarBorrador();

                                AlertDialog.Builder builderExito = new AlertDialog.Builder(EncuestaTiendaActivity.this);
                                builderExito.setTitle("Proceso finalizado");
                                builderExito.setMessage(mensaje);
                                builderExito.setCancelable(false);
                                builderExito.setPositiveButton("OK", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface dialogInterface, int i) {
                                        dialogInterface.dismiss();
                                        finish();
                                    }
                                });
                                builderExito.show();
                            } else {
                                // Error reportado por el servidor al registrar el detalle
                                encuestaEnviada = false;
                                mostrarDialogoError(mensaje);
                            }
                        }
                    });

                    service2.executeOnExecutor(android.os.AsyncTask.THREAD_POOL_EXECUTOR, ListElement.toString());

                } catch (JSONException e) {
                    if (dialog.isShowing()) dialog.dismiss();
                    mostrarDialogoError("Error al procesar la respuesta del encabezado: " + e.getMessage());
                } catch (Exception e) {
                    if (dialog.isShowing()) dialog.dismiss();
                    mostrarDialogoError("Ocurrió un error inesperado al registrar la encuesta: " + e.getMessage());
                }
            } else {
                if (dialog.isShowing()) dialog.dismiss();
                mostrarDialogoError(result != null ? result : "Error de comunicación con el servidor al registrar el encabezado.");
            }
        });

        String nombreRecibe = etNombreRecibe != null ? etNombreRecibe.getText().toString().trim() : "";
        String cargoRecibe = etCargoRecibe != null ? etCargoRecibe.getText().toString().trim() : "";
        String medidasCorrectivas = etMedidasCorrectivas != null ? etMedidasCorrectivas.getText().toString().trim() : "";
        String firmaBase64 = this.firmaRecibeBase64 != null ? this.firmaRecibeBase64 : "";
        String firmaInspBase64 = this.firmaInspectorBase64 != null ? this.firmaInspectorBase64 : "";

        service.executeOnExecutor(android.os.AsyncTask.THREAD_POOL_EXECUTOR, idtienda, idempleado, idencuesta, nombreRecibe, cargoRecibe, medidasCorrectivas, firmaBase64, firmaInspBase64);
    }

    private void mostrarDialogoError(String mensaje) {
        AlertDialog.Builder builderError = new AlertDialog.Builder(this);
        builderError.setTitle("Error al enviar encuesta");
        builderError.setMessage(mensaje + "\n\nSus respuestas no se han perdido. Verifique su conexión y vuelva a presionar 'Enviar Encuesta'.");
        builderError.setPositiveButton("Entendido", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                dialogInterface.dismiss();
            }
        });
        builderError.show();
    }

    private void cargarEmpleadosTienda(String tiendaId) {
        ObtenerEmpleadosTiendaAPP service = new ObtenerEmpleadosTiendaAPP(this, new ObtenerEmpleadosTiendaAPP.OnEmpleadosObtenidosListener() {
            @Override
            public void onResultado(String result) {
                if (result != null && !result.startsWith("Error")) {
                    try {
                        org.json.JSONArray jsonArray = new org.json.JSONArray(result);
                        List<String> nombresConCargo = new ArrayList<>();
                        for (int i = 0; i < jsonArray.length(); i++) {
                            org.json.JSONObject emp = jsonArray.getJSONObject(i);
                            String nombre = emp.optString("nombre", "");
                            String cargo = emp.optString("cargo", "");
                            if (!nombre.isEmpty()) {
                                if (!cargo.isEmpty()) {
                                    nombresConCargo.add(nombre + " - " + cargo);
                                } else {
                                    nombresConCargo.add(nombre);
                                }
                            }
                        }
                        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                                EncuestaTiendaActivity.this,
                                android.R.layout.simple_dropdown_item_1line,
                                nombresConCargo
                        );
                        if (etNombreRecibe != null) {
                            etNombreRecibe.setAdapter(adapter);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
        });
        service.executeOnExecutor(android.os.AsyncTask.THREAD_POOL_EXECUTOR, tiendaId);
    }

    public interface AsyncTaskListener {
        void datos(boolean exito, String result);
    }

/*

    AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
                    builder.setTitle("¿Esta seguro de realizar esta encuesta?");
                    builder.setPositiveButton("Aceptar", new DialogInterface.OnClickListener() {
        @Override
        public void onClick(DialogInterface dialogInterface, int i) {
            ObtenerEncuestaDetalleTiendas();
            dialogInterface.dismiss();
        }
    });
                    builder.setNegativeButton("Cancelar", new DialogInterface.OnClickListener() {
        @Override
        public void onClick(DialogInterface dialogInterface, int i) {

        }
    });
                    builder.show();
*/
}