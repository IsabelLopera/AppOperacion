package com.example.appoperaciones;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.appoperaciones.Clases.ActasCatalogos;
import com.example.appoperaciones.Clases.ActasCatalogos.EmpleadoItem;
import com.example.appoperaciones.Clases.ActasCatalogos.TiendaItem;
import com.example.appoperaciones.Clases.ActasCatalogos.TipoActaItem;
import com.example.appoperaciones.Clases.ActasUiHelper;
import com.example.appoperaciones.Servicios.ActasApiClient;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Formulario dinámico para crear, editar y capturar firmas en cualquier formato de Acta Digital.
 */
public class ActaFormularioActivity extends AppCompatActivity {

    public static final String EXTRA_IDACTA = "extra_idacta";
    public static final String EXTRA_IDTIPOACTA = "extra_idtipoacta";

    private int idActa;
    private int idTipoActa;
    private JSONObject esquemaActual = new JSONObject();
    private JSONObject actaExistente = null;

    private TextView tvSubtitulo;
    private Spinner spEstado;
    private ProgressBar pbLoading;
    private LinearLayout container;
    private Button btnGuardar, btnCancelar;

    // Controles de cabecera
    private EditText etAsunto, etLugar, etCargoColaborador;
    private TextView tvQuienRealiza, tvColaborador, tvFecha, tvHoraInicio, tvHoraFin;
    private Spinner spTienda;
    private RadioGroup rgSubtipo;
    private int selectedQuienId = 0;
    private String selectedQuienNombre = "";
    private Integer selectedColaboradorId = null;

    // Secciones de texto dinámicas (clave -> EditText / TextView fecha)
    private final Map<String, EditText> camposTextoMap = new LinkedHashMap<>();
    private final Map<String, TextView> camposFechaExtraMap = new LinkedHashMap<>();

    // Tablas dinámicas (clave_tabla -> lista de filas)
    private final Map<String, List<TablaRowHolder>> tablasMap = new LinkedHashMap<>();

    // Firmas fijas al pie
    private final List<FirmaSlotHolder> firmasSlots = new ArrayList<>();

    private final List<TiendaOption> tiendaOptions = new ArrayList<>();
    private boolean userTouchedTienda = false;

    private static final String PREFS_DRAFT_ACTAS = "draft_actas";
    private static final long DRAFT_TTL_MS = 24L * 60L * 60L * 1000L;
    private boolean actaGuardada = false;
    private boolean formularioListo = false;

    private static class TiendaOption {
        final Integer idtienda;
        final String nombre;

        TiendaOption(Integer idtienda, String nombre) {
            this.idtienda = idtienda;
            this.nombre = nombre;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    private static class TablaRowHolder {
        int idfila = 0;
        Integer idempleado = null;
        String firmaData = "";
        View rootView;
        TextView tvEmpleadoBtn;
        ImageView ivFirmaPreview;
        TextView tvSinFirma;
        final Map<String, View> colWidgets = new HashMap<>();
    }

    private static class FirmaSlotHolder {
        String claveRol;
        String etiquetaRol;
        Integer idempleado = null;
        String firmaData = "";
        TextView tvEmpleadoBtn;
        EditText etNombre, etCargo;
        ImageView ivPreview;
        TextView tvSinFirma, tvEstadoBadge;
        Button btnFirmar;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_acta_formulario);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Diligenciar Acta");
        }

        idActa = getIntent().getIntExtra(EXTRA_IDACTA, 0);
        idTipoActa = getIntent().getIntExtra(EXTRA_IDTIPOACTA, 0);

        tvSubtitulo = findViewById(R.id.tv_form_subtitulo);
        spEstado = findViewById(R.id.sp_form_estado);
        pbLoading = findViewById(R.id.pb_form_loading);
        container = findViewById(R.id.container_form_dinamico);
        btnGuardar = findViewById(R.id.btn_form_guardar);
        btnCancelar = findViewById(R.id.btn_form_cancelar);

        String[] estados = {"En Seguimiento", "Borrador", "Firmada", "Cerrada"};
        ArrayAdapter<String> estAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, estados);
        estAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spEstado.setAdapter(estAdapter);

        btnCancelar.setOnClickListener(v -> confirmarSalida());
        btnGuardar.setOnClickListener(v -> guardarActa());

        iniciarCarga();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (!actaGuardada && formularioListo && !isFinishing()) {
            guardarBorrador();
        }
    }

    @Override
    public void onBackPressed() {
        if (!actaGuardada && formularioListo && !isFinishing()) {
            guardarBorrador();
            Toast.makeText(this, "Borrador guardado automáticamente.", Toast.LENGTH_SHORT).show();
        }
        super.onBackPressed();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            if (!actaGuardada && formularioListo && !isFinishing()) {
                guardarBorrador();
                Toast.makeText(this, "Borrador guardado automáticamente.", Toast.LENGTH_SHORT).show();
            }
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void iniciarCarga() {
        pbLoading.setVisibility(View.VISIBLE);
        btnGuardar.setEnabled(false);

        if (!ActasCatalogos.getInstance().isReady()) {
            ActasApiClient.obtenerTiposYCatalogos(new ActasApiClient.ApiCallback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    ActasCatalogos.getInstance().updateFromResponse(data);
                    continuarCargaDespuesDeCatalogos();
                }

                @Override
                public void onError(String message) {
                    pbLoading.setVisibility(View.GONE);
                    Toast.makeText(ActaFormularioActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        } else {
            continuarCargaDespuesDeCatalogos();
        }
    }

    private void continuarCargaDespuesDeCatalogos() {
        if (idActa > 0) {
            ActasApiClient.obtenerDetalleActa(idActa, new ActasApiClient.ApiCallback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    pbLoading.setVisibility(View.GONE);
                    btnGuardar.setEnabled(true);
                    actaExistente = data;
                    idTipoActa = data.optInt("idtipoacta", idTipoActa);
                    esquemaActual = data.optJSONObject("esquema");
                    if (esquemaActual == null) esquemaActual = new JSONObject();
                    String numStr = data.isNull("numero_acta") ? ("#" + idActa) : ("Acta N° " + data.optInt("numero_acta"));
                    tvSubtitulo.setText("Editando " + data.optString("tipo_nombre", "Acta") + " (" + numStr + ")");
                    if (getSupportActionBar() != null) {
                        getSupportActionBar().setTitle("Editar " + data.optString("tipo_nombre", "Acta"));
                    }
                    setSpinnerSelection(spEstado, data.optString("estado", "En Seguimiento"));
                    JSONObject borrador = cargarBorrador();
                    if (borrador != null) {
                        actaExistente = borrador;
                        setSpinnerSelection(spEstado, borrador.optString("estado", data.optString("estado", "En Seguimiento")));
                        Toast.makeText(ActaFormularioActivity.this, "Se recuperó un borrador guardado localmente.", Toast.LENGTH_SHORT).show();
                    }
                    renderFormulario();
                }

                @Override
                public void onError(String message) {
                    pbLoading.setVisibility(View.GONE);
                    Toast.makeText(ActaFormularioActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        } else {
            pbLoading.setVisibility(View.GONE);
            btnGuardar.setEnabled(true);
            TipoActaItem tipo = ActasCatalogos.getInstance().findTipoById(idTipoActa);
            if (tipo == null) {
                Toast.makeText(this, "No se encontró la definición del tipo de acta.", Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            esquemaActual = tipo.esquema != null ? tipo.esquema : new JSONObject();
            String consLabel = tipo.usaConsecutivo ? " (Consecutivo automático)" : "";
            tvSubtitulo.setText("Nueva: " + tipo.nombre + consLabel);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle(tipo.nombre);
            }
            JSONObject borrador = cargarBorrador();
            if (borrador != null) {
                actaExistente = borrador;
                setSpinnerSelection(spEstado, borrador.optString("estado", "En Seguimiento"));
                Toast.makeText(this, "Se recuperó un borrador guardado localmente.", Toast.LENGTH_SHORT).show();
            }
            renderFormulario();
        }
    }

    private void renderFormulario() {
        container.removeAllViews();
        camposTextoMap.clear();
        camposFechaExtraMap.clear();
        tablasMap.clear();
        firmasSlots.clear();
        userTouchedTienda = false;

        JSONObject datos = actaExistente != null && actaExistente.optJSONObject("datos") != null
                ? actaExistente.optJSONObject("datos") : new JSONObject();
        JSONObject tablasData = actaExistente != null && actaExistente.optJSONObject("tablas") != null
                ? actaExistente.optJSONObject("tablas") : new JSONObject();
        JSONArray firmasData = actaExistente != null && actaExistente.optJSONArray("firmas") != null
                ? actaExistente.optJSONArray("firmas") : new JSONArray();

        // Resolver usuario logueado por documento en SharedPreferences
        SharedPreferences prefs = getSharedPreferences("SESIONES", Context.MODE_PRIVATE);
        String docSesion = prefs.getString("documento", "");
        int loggedEmpId = ActasCatalogos.getInstance().findEmpleadoIdByDocumento(docSesion);
        EmpleadoItem loggedEmp = loggedEmpId > 0 ? ActasCatalogos.getInstance().findEmpleadoById(loggedEmpId) : null;
        FirebaseUser fbUser = FirebaseAuth.getInstance().getCurrentUser();
        String fallbackName = fbUser != null && fbUser.getDisplayName() != null ? fbUser.getDisplayName() : "";

        selectedQuienId = actaExistente != null ? actaExistente.optInt("idempleado_crea", loggedEmpId) : loggedEmpId;
        selectedQuienNombre = datos.optString("quien_realiza",
                actaExistente != null ? actaExistente.optString("nombre_crea", "") : (loggedEmp != null ? loggedEmp.nombreLargo : fallbackName));

        if (actaExistente != null && !actaExistente.isNull("idempleado_colaborador")) {
            selectedColaboradorId = actaExistente.optInt("idempleado_colaborador", 0);
            if (selectedColaboradorId == 0) selectedColaboradorId = null;
        } else {
            selectedColaboradorId = null;
        }

        // 1. BLOQUE INFORMACIÓN BÁSICA
        LinearLayout infoCard = addSectionCard("INFORMACIÓN BÁSICA");

        addLabel(infoCard, esquemaActual.optString("etiqueta_asunto", "Asunto / Propósito") + " *");
        etAsunto = addEditText(infoCard, actaExistente != null ? actaExistente.optString("asunto", "") : "",
                esquemaActual.optString("placeholder_asunto", "Describa brevemente el propósito o motivo..."), false);

        if (esquemaActual.optBoolean("usa_colaborador_cabecera", false)) {
            addLabel(infoCard, esquemaActual.optString("etiqueta_quien_realiza", "Quién realiza"));
            EmpleadoItem qEmp = selectedQuienId > 0 ? ActasCatalogos.getInstance().findEmpleadoById(selectedQuienId) : null;
            tvQuienRealiza = addPickerBox(infoCard,
                    qEmp != null ? qEmp.toString() : (!selectedQuienNombre.isEmpty() ? selectedQuienNombre : "Seleccionar responsable..."));
            tvQuienRealiza.setOnClickListener(v -> ActasUiHelper.showSearchableEmpleadoDialog(
                    this, "Quién realiza", ActasCatalogos.getInstance().getEmpleados(), emp -> {
                        if (emp != null) {
                            selectedQuienId = emp.id;
                            selectedQuienNombre = emp.nombreLargo;
                            tvQuienRealiza.setText(emp.toString());
                        } else {
                            selectedQuienId = 0;
                            selectedQuienNombre = "";
                            tvQuienRealiza.setText("Seleccionar responsable...");
                        }
                    }));

            addLabel(infoCard, esquemaActual.optString("etiqueta_colaborador", "Colaborador"));
            EmpleadoItem colEmp = selectedColaboradorId != null ? ActasCatalogos.getInstance().findEmpleadoById(selectedColaboradorId) : null;
            String colLabel = colEmp != null ? colEmp.toString()
                    : (actaExistente != null && !actaExistente.optString("nombre_colaborador", "").isEmpty()
                    ? actaExistente.optString("nombre_colaborador") : "Seleccionar colaborador...");
            tvColaborador = addPickerBox(infoCard, colLabel);

            addLabel(infoCard, "Cargo del colaborador");
            String cargoColVal = datos.optString("cargo_colaborador",
                    actaExistente != null ? actaExistente.optString("cargo_colaborador", "") : "");
            etCargoColaborador = addEditText(infoCard, cargoColVal, "Cargo en la empresa...", false);

            tvColaborador.setOnClickListener(v -> ActasUiHelper.showSearchableEmpleadoDialog(
                    this, "Seleccionar Colaborador", ActasCatalogos.getInstance().getEmpleados(), emp -> {
                        if (emp != null) {
                            selectedColaboradorId = emp.id;
                            tvColaborador.setText(emp.toString());
                            etCargoColaborador.setText(emp.cargo);
                        } else {
                            selectedColaboradorId = null;
                            tvColaborador.setText("Seleccionar colaborador...");
                        }
                    }));
        }

        // Sede / Tienda
        addLabel(infoCard, "Sede / Tienda");
        spTienda = new Spinner(this);
        tiendaOptions.clear();
        tiendaOptions.add(new TiendaOption(null, "-- Seleccione sede / tienda --"));
        for (TiendaItem t : ActasCatalogos.getInstance().getTiendas()) {
            tiendaOptions.add(new TiendaOption(t.idtienda, t.nombre));
        }
        ArrayAdapter<TiendaOption> tiendaAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, tiendaOptions);
        tiendaAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTienda.setAdapter(tiendaAdapter);
        infoCard.addView(spTienda, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42)));

        if (actaExistente != null && !actaExistente.isNull("idtienda")) {
            int tid = actaExistente.optInt("idtienda", -1);
            for (int i = 0; i < tiendaOptions.size(); i++) {
                if (tiendaOptions.get(i).idtienda != null && tiendaOptions.get(i).idtienda == tid) {
                    spTienda.setSelection(i, false);
                    break;
                }
            }
        }

        addLabel(infoCard, esquemaActual.optString("etiqueta_lugar", "Lugar"));
        etLugar = addEditText(infoCard, actaExistente != null ? actaExistente.optString("lugar", "") : "",
                "Ej: Oficina Central, Tienda América...", false);

        spTienda.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!userTouchedTienda) {
                    userTouchedTienda = true;
                    return;
                }
                TiendaOption opt = tiendaOptions.get(position);
                if (opt.idtienda != null) {
                    etLugar.setText(opt.nombre);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Fecha
        addLabel(infoCard, "Fecha *");
        String hoy = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String fechaInit = actaExistente != null ? actaExistente.optString("fecha_acta", hoy) : hoy;
        tvFecha = addPickerBox(infoCard, fechaInit);
        tvFecha.setOnClickListener(v -> ActasUiHelper.showDatePicker(this, tvFecha.getText().toString(),
                val -> tvFecha.setText(val)));

        // Horas opcionales
        if (esquemaActual.optBoolean("usa_horas", false)) {
            LinearLayout rowHoras = new LinearLayout(this);
            rowHoras.setOrientation(LinearLayout.HORIZONTAL);
            infoCard.addView(rowHoras);

            LinearLayout col1 = new LinearLayout(this);
            col1.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams c1p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            c1p.setMarginEnd(dp(8));
            rowHoras.addView(col1, c1p);
            addLabel(col1, "Hora Inicio");
            tvHoraInicio = addPickerBox(col1, actaExistente != null ? actaExistente.optString("hora_inicio", "") : "");
            tvHoraInicio.setHint("HH:mm");
            tvHoraInicio.setOnClickListener(v -> ActasUiHelper.showTimePicker(this, tvHoraInicio.getText().toString(),
                    val -> tvHoraInicio.setText(val)));

            LinearLayout col2 = new LinearLayout(this);
            col2.setOrientation(LinearLayout.VERTICAL);
            rowHoras.addView(col2, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            addLabel(col2, "Hora Fin");
            tvHoraFin = addPickerBox(col2, actaExistente != null ? actaExistente.optString("hora_fin", "") : "");
            tvHoraFin.setHint("HH:mm");
            tvHoraFin.setOnClickListener(v -> ActasUiHelper.showTimePicker(this, tvHoraFin.getText().toString(),
                    val -> tvHoraFin.setText(val)));
        }

        // Opciones subtipo
        JSONArray opsSubtipo = esquemaActual.optJSONArray("opciones_subtipo");
        if (opsSubtipo != null && opsSubtipo.length() > 0) {
            addLabel(infoCard, esquemaActual.optString("etiqueta_subtipo", "Tipo"));
            rgSubtipo = new RadioGroup(this);
            rgSubtipo.setOrientation(LinearLayout.HORIZONTAL);
            String subVal = actaExistente != null ? actaExistente.optString("subtipo", "") : opsSubtipo.optString(0, "");
            for (int i = 0; i < opsSubtipo.length(); i++) {
                String op = opsSubtipo.optString(i, "");
                RadioButton rb = new RadioButton(this);
                rb.setText(op);
                rb.setId(View.generateViewId());
                rgSubtipo.addView(rb);
                if (op.equals(subVal) || (subVal.isEmpty() && i == 0)) {
                    rb.setChecked(true);
                }
            }
            infoCard.addView(rgSubtipo);
        }

        // 2. TABLAS ANTES DE TEXTO (asistencia)
        JSONArray tablasDef = esquemaActual.optJSONArray("tablas");
        renderTablesGroup(tablasDef, tablasData, true);

        // 3. SECCIONES DE TEXTO
        JSONArray secs = esquemaActual.optJSONArray("secciones_texto");
        if (secs != null) {
            for (int i = 0; i < secs.length(); i++) {
                JSONObject sec = secs.optJSONObject(i);
                if (sec == null) continue;
                String clave = sec.optString("clave", "");
                LinearLayout secCard = addSectionCard(sec.optString("titulo", clave));

                String guia = sec.optString("guia", "").trim();
                if (!guia.isEmpty()) {
                    addGuideBox(secCard, guia);
                }

                if ("textarea_con_fecha".equals(sec.optString("tipo"))) {
                    String claveF = sec.optString("clave_fecha", "seguimiento_fecha");
                    addLabel(secCard, "Fecha de seguimiento");
                    TextView tvF = addPickerBox(secCard, datos.optString(claveF, ""));
                    tvF.setHint("Seleccionar fecha...");
                    tvF.setOnClickListener(v -> ActasUiHelper.showDatePicker(this, tvF.getText().toString(),
                            val -> tvF.setText(val)));
                    camposFechaExtraMap.put(claveF, tvF);
                }

                EditText et = addEditText(secCard, datos.optString(clave, ""), sec.optString("placeholder", ""), true);
                et.setMinLines(Math.max(3, sec.optInt("rows", 4)));
                camposTextoMap.put(clave, et);
            }
        }

        // 4. TABLAS AL FINAL (compromisos u otras)
        renderTablesGroup(tablasDef, tablasData, false);

        // 5. FIRMAS FIJAS AL PIE
        JSONArray schemaFirmas = esquemaActual.optJSONArray("firmas");
        if (schemaFirmas != null && schemaFirmas.length() > 0) {
            Map<String, JSONObject> firmaByRol = new HashMap<>();
            for (int i = 0; i < firmasData.length(); i++) {
                JSONObject f = firmasData.optJSONObject(i);
                if (f != null) firmaByRol.put(f.optString("clave_rol", ""), f);
            }

            LinearLayout fCard = addSectionCard("FIRMAS DE APROBACIÓN / PARTICIPACIÓN");
            for (int i = 0; i < schemaFirmas.length(); i++) {
                JSONObject sf = schemaFirmas.optJSONObject(i);
                if (sf == null) continue;
                String claveRol = sf.optString("clave_rol", "firma_" + i);
                String etiqRol = sf.optString("etiqueta", claveRol);
                JSONObject fAct = firmaByRol.get(claveRol);
                addFirmaSlotView(fCard, claveRol, etiqRol, fAct);
            }
        }
        formularioListo = true;
    }

    private void renderTablesGroup(JSONArray tablasDef, JSONObject tablasData, boolean onlyAsistencia) {
        if (tablasDef == null) return;
        for (int i = 0; i < tablasDef.length(); i++) {
            JSONObject tDef = tablasDef.optJSONObject(i);
            if (tDef == null) continue;
            String clave = tDef.optString("clave", "");
            boolean isAsis = "asistencia".equals(clave);
            if (onlyAsistencia && !isAsis) continue;
            if (!onlyAsistencia && isAsis) continue;

            LinearLayout tCard = addSectionCard(null);
            LinearLayout hdr = new LinearLayout(this);
            hdr.setOrientation(LinearLayout.HORIZONTAL);
            hdr.setGravity(Gravity.CENTER_VERTICAL);
            tCard.addView(hdr);

            TextView tvTit = new TextView(this);
            tvTit.setText(tDef.optString("titulo", clave));
            tvTit.setTextSize(13f);
            tvTit.setTypeface(null, Typeface.BOLD);
            tvTit.setTextColor(0xFF1F3764);
            hdr.addView(tvTit, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Button btnAddRow = new Button(this);
            btnAddRow.setText("+ Agregar");
            btnAddRow.setTextSize(11.5f);
            btnAddRow.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF1F3764));
            btnAddRow.setTextColor(0xFFFFFFFF);
            hdr.addView(btnAddRow, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));

            LinearLayout rowsContainer = new LinearLayout(this);
            rowsContainer.setOrientation(LinearLayout.VERTICAL);
            rowsContainer.setPadding(0, dp(8), 0, 0);
            tCard.addView(rowsContainer);

            List<TablaRowHolder> rowList = new ArrayList<>();
            tablasMap.put(clave, rowList);

            JSONArray filas = tablasData.optJSONArray(clave);
            if (filas != null && filas.length() > 0) {
                for (int r = 0; r < filas.length(); r++) {
                    addTablaRowView(rowsContainer, rowList, tDef, filas.optJSONObject(r));
                }
            } else {
                addTablaRowView(rowsContainer, rowList, tDef, null);
            }

            btnAddRow.setOnClickListener(v -> addTablaRowView(rowsContainer, rowList, tDef, null));
        }
    }

    private void addTablaRowView(LinearLayout rowsContainer,
                                 List<TablaRowHolder> rowList,
                                 JSONObject tDef,
                                 JSONObject filaObj) {
        TablaRowHolder holder = new TablaRowHolder();
        if (filaObj != null) {
            holder.idfila = filaObj.optInt("idfila", 0);
            if (!filaObj.isNull("idempleado") && filaObj.optInt("idempleado", 0) > 0) {
                holder.idempleado = filaObj.optInt("idempleado");
            }
            holder.firmaData = filaObj.optString("firma", "");
        }
        JSONObject datosFila = filaObj != null && filaObj.optJSONObject("datos") != null
                ? filaObj.optJSONObject("datos") : new JSONObject();

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(0xFFF8FAFC);
        box.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.bottomMargin = dp(10);
        holder.rootView = box;

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(topBar);

        TextView tvNum = new TextView(this);
        tvNum.setText("Fila #" + (rowList.size() + 1));
        tvNum.setTextSize(12f);
        tvNum.setTypeface(null, Typeface.BOLD);
        tvNum.setTextColor(0xFF475569);
        topBar.addView(tvNum, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button btnDel = new Button(this);
        btnDel.setText("Quitar");
        btnDel.setTextSize(11f);
        btnDel.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFDC2626));
        btnDel.setTextColor(0xFFFFFFFF);
        topBar.addView(btnDel, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(32)));
        btnDel.setOnClickListener(v -> {
            rowsContainer.removeView(box);
            rowList.remove(holder);
        });

        JSONArray cols = tDef.optJSONArray("columnas");
        if (cols != null) {
            for (int c = 0; c < cols.length(); c++) {
                JSONObject col = cols.optJSONObject(c);
                if (col == null) continue;
                String colClave = col.optString("clave", "");
                String colEtiq = col.optString("etiqueta", colClave);
                String colTipo = col.optString("tipo", "text");
                String val = datosFila.optString(colClave, "");

                addLabel(box, colEtiq);

                if ("empleado_select".equals(colTipo)) {
                    EmpleadoItem emp = holder.idempleado != null
                            ? ActasCatalogos.getInstance().findEmpleadoById(holder.idempleado) : null;
                    TextView tvEmp = addPickerBox(box, emp != null ? emp.toString() : "Seleccionar de nómina (opcional)...");
                    holder.tvEmpleadoBtn = tvEmp;
                    tvEmp.setOnClickListener(v -> ActasUiHelper.showSearchableEmpleadoDialog(
                            this, colEtiq, ActasCatalogos.getInstance().getEmpleados(), selected -> {
                                if (selected != null) {
                                    holder.idempleado = selected.id;
                                    tvEmp.setText(selected.toString());
                                    if (holder.colWidgets.get("nombre") instanceof EditText) {
                                        ((EditText) holder.colWidgets.get("nombre")).setText(selected.nombreLargo);
                                    }
                                    if (holder.colWidgets.get("responsable") instanceof EditText) {
                                        ((EditText) holder.colWidgets.get("responsable")).setText(selected.nombreLargo);
                                    }
                                    if (holder.colWidgets.get("cargo") instanceof EditText) {
                                        ((EditText) holder.colWidgets.get("cargo")).setText(selected.cargo);
                                    }
                                } else {
                                    holder.idempleado = null;
                                    tvEmp.setText("Seleccionar de nómina (opcional)...");
                                }
                            }));
                } else if ("radio".equals(colTipo)) {
                    JSONArray ops = col.optJSONArray("opciones");
                    RadioGroup rg = new RadioGroup(this);
                    rg.setOrientation(LinearLayout.HORIZONTAL);
                    int len = ops != null ? ops.length() : 0;
                    for (int o = 0; o < len; o++) {
                        String op = ops.optString(o, "");
                        RadioButton rb = new RadioButton(this);
                        rb.setText(op);
                        rb.setId(View.generateViewId());
                        rg.addView(rb);
                        if (op.equals(val) || (val.isEmpty() && o == 0)) {
                            rb.setChecked(true);
                        }
                    }
                    box.addView(rg);
                    holder.colWidgets.put(colClave, rg);
                } else if ("select".equals(colTipo)) {
                    JSONArray ops = col.optJSONArray("opciones");
                    List<String> listOps = new ArrayList<>();
                    if (ops != null) {
                        for (int o = 0; o < ops.length(); o++) listOps.add(ops.optString(o, ""));
                    }
                    Spinner sp = new Spinner(this);
                    ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, listOps);
                    ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    sp.setAdapter(ad);
                    setSpinnerSelection(sp, val);
                    box.addView(sp, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40)));
                    holder.colWidgets.put(colClave, sp);
                } else if ("date".equals(colTipo)) {
                    TextView tvDate = addPickerBox(box, val);
                    tvDate.setHint("yyyy-MM-dd");
                    tvDate.setOnClickListener(v -> ActasUiHelper.showDatePicker(this, tvDate.getText().toString(),
                            picked -> tvDate.setText(picked)));
                    holder.colWidgets.put(colClave, tvDate);
                } else {
                    EditText et = addEditText(box, val, colEtiq, false);
                    holder.colWidgets.put(colClave, et);
                }
            }
        }

        if (tDef.optBoolean("con_firma", false)) {
            addLabel(box, "Firma digital");
            LinearLayout fBox = new LinearLayout(this);
            fBox.setOrientation(LinearLayout.HORIZONTAL);
            fBox.setGravity(Gravity.CENTER_VERTICAL);
            box.addView(fBox);

            holder.ivFirmaPreview = new ImageView(this);
            holder.ivFirmaPreview.setBackgroundResource(R.drawable.bg_signature_box);
            holder.ivFirmaPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            fBox.addView(holder.ivFirmaPreview, new LinearLayout.LayoutParams(0, dp(64), 1f));

            holder.tvSinFirma = new TextView(this);
            holder.tvSinFirma.setText("Sin firma");
            holder.tvSinFirma.setTextSize(12f);
            holder.tvSinFirma.setTextColor(0xFF94A3B8);
            holder.tvSinFirma.setPadding(dp(8), 0, dp(8), 0);
            fBox.addView(holder.tvSinFirma);

            Button btnFirmar = new Button(this);
            btnFirmar.setText("Firmar");
            btnFirmar.setTextSize(11.5f);
            btnFirmar.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF0284C7));
            btnFirmar.setTextColor(0xFFFFFFFF);
            LinearLayout.LayoutParams bfLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38));
            bfLp.setMarginStart(dp(8));
            fBox.addView(btnFirmar, bfLp);

            Button btnLimpiar = new Button(this);
            btnLimpiar.setText("X");
            btnLimpiar.setTextSize(11.5f);
            btnLimpiar.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF64748B));
            btnLimpiar.setTextColor(0xFFFFFFFF);
            LinearLayout.LayoutParams blLp = new LinearLayout.LayoutParams(dp(44), dp(38));
            blLp.setMarginStart(dp(6));
            fBox.addView(btnLimpiar, blLp);

            refreshPreviewImage(holder.firmaData, holder.ivFirmaPreview, holder.tvSinFirma);

            btnFirmar.setOnClickListener(v -> {
                String labelNombre = "Asistente";
                if (holder.colWidgets.get("nombre") instanceof EditText) {
                    String n = ((EditText) holder.colWidgets.get("nombre")).getText().toString().trim();
                    if (!n.isEmpty()) labelNombre = n;
                }
                ActasUiHelper.showSignatureDialog(this, "Firma de " + labelNombre, dataUri -> {
                    holder.firmaData = dataUri;
                    refreshPreviewImage(holder.firmaData, holder.ivFirmaPreview, holder.tvSinFirma);
                });
            });

            btnLimpiar.setOnClickListener(v -> {
                holder.firmaData = "";
                refreshPreviewImage(holder.firmaData, holder.ivFirmaPreview, holder.tvSinFirma);
            });
        }

        rowsContainer.addView(box, blp);
        rowList.add(holder);
    }

    private void addFirmaSlotView(LinearLayout parent, String claveRol, String etiqRol, JSONObject fAct) {
        FirmaSlotHolder slot = new FirmaSlotHolder();
        slot.claveRol = claveRol;
        slot.etiquetaRol = etiqRol;
        if (fAct != null) {
            if (!fAct.isNull("idempleado") && fAct.optInt("idempleado", 0) > 0) {
                slot.idempleado = fAct.optInt("idempleado");
            }
            slot.firmaData = fAct.optString("firma", "");
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(0xFFF8FAFC);
        box.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.bottomMargin = dp(10);
        parent.addView(box, blp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(top);

        TextView tvRol = new TextView(this);
        tvRol.setText(etiqRol);
        tvRol.setTextSize(13f);
        tvRol.setTypeface(null, Typeface.BOLD);
        tvRol.setTextColor(0xFF1F3764);
        top.addView(tvRol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        slot.tvEstadoBadge = new TextView(this);
        String fechaFirma = fAct != null ? fAct.optString("fecha_firma", "") : "";
        slot.tvEstadoBadge.setText(!fechaFirma.isEmpty() ? ("Firmado " + fechaFirma) : (!slot.firmaData.isEmpty() ? "Firmado" : "Pendiente"));
        slot.tvEstadoBadge.setTextSize(11f);
        slot.tvEstadoBadge.setTextColor(!slot.firmaData.isEmpty() ? 0xFF0F766E : 0xFF64748B);
        slot.tvEstadoBadge.setTypeface(null, Typeface.BOLD);
        top.addView(slot.tvEstadoBadge);

        addLabel(box, "Seleccionar colaborador (nómina)");
        EmpleadoItem fEmp = slot.idempleado != null ? ActasCatalogos.getInstance().findEmpleadoById(slot.idempleado) : null;
        slot.tvEmpleadoBtn = addPickerBox(box, fEmp != null ? fEmp.toString() : "Seleccionar firmante (opcional)...");

        addLabel(box, "Nombre firmante");
        slot.etNombre = addEditText(box, fAct != null ? fAct.optString("nombre_firmante", "") : "", "Nombre completo...", false);

        addLabel(box, "Cargo firmante");
        slot.etCargo = addEditText(box, fAct != null ? fAct.optString("cargo_firmante", "") : "", "Cargo...", false);

        slot.tvEmpleadoBtn.setOnClickListener(v -> ActasUiHelper.showSearchableEmpleadoDialog(
                this, etiqRol, ActasCatalogos.getInstance().getEmpleados(), emp -> {
                    if (emp != null) {
                        slot.idempleado = emp.id;
                        slot.tvEmpleadoBtn.setText(emp.toString());
                        slot.etNombre.setText(emp.nombreLargo);
                        slot.etCargo.setText(emp.cargo);
                    } else {
                        slot.idempleado = null;
                        slot.tvEmpleadoBtn.setText("Seleccionar firmante (opcional)...");
                    }
                }));

        addLabel(box, "Trazo de firma");
        slot.ivPreview = new ImageView(this);
        slot.ivPreview.setBackgroundResource(R.drawable.bg_signature_box);
        slot.ivPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(100));
        ivLp.bottomMargin = dp(6);
        box.addView(slot.ivPreview, ivLp);

        slot.tvSinFirma = new TextView(this);
        slot.tvSinFirma.setText("Sin firma digital registrada");
        slot.tvSinFirma.setTextSize(12f);
        slot.tvSinFirma.setTextColor(0xFF94A3B8);
        slot.tvSinFirma.setGravity(Gravity.CENTER);
        box.addView(slot.tvSinFirma);

        refreshPreviewImage(slot.firmaData, slot.ivPreview, slot.tvSinFirma);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);
        actions.setPadding(0, dp(6), 0, 0);
        box.addView(actions);

        Button btnLimpiar = new Button(this);
        btnLimpiar.setText("Limpiar");
        btnLimpiar.setTextSize(11.5f);
        btnLimpiar.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF64748B));
        btnLimpiar.setTextColor(0xFFFFFFFF);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        lLp.setMarginEnd(dp(8));
        actions.addView(btnLimpiar, lLp);

        slot.btnFirmar = new Button(this);
        slot.btnFirmar.setText(slot.firmaData.isEmpty() ? "Firmar" : "Cambiar Firma");
        slot.btnFirmar.setTextSize(11.5f);
        slot.btnFirmar.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF1F3764));
        slot.btnFirmar.setTextColor(0xFFFFFFFF);
        actions.addView(slot.btnFirmar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));

        btnLimpiar.setOnClickListener(v -> {
            slot.firmaData = "";
            refreshPreviewImage(slot.firmaData, slot.ivPreview, slot.tvSinFirma);
            slot.tvEstadoBadge.setText("Pendiente");
            slot.tvEstadoBadge.setTextColor(0xFF64748B);
            slot.btnFirmar.setText("Firmar");
        });

        slot.btnFirmar.setOnClickListener(v -> ActasUiHelper.showSignatureDialog(this, etiqRol, dataUri -> {
            slot.firmaData = dataUri;
            refreshPreviewImage(slot.firmaData, slot.ivPreview, slot.tvSinFirma);
            slot.tvEstadoBadge.setText("Firmado (pendiente guardar)");
            slot.tvEstadoBadge.setTextColor(0xFF0F766E);
            slot.btnFirmar.setText("Cambiar Firma");
        }));

        firmasSlots.add(slot);
    }

    private void refreshPreviewImage(String firmaData, ImageView iv, TextView tvEmpty) {
        Bitmap bmp = ActasCatalogos.decodeSignatureBitmap(firmaData);
        if (bmp != null) {
            iv.setImageBitmap(bmp);
            iv.setVisibility(View.VISIBLE);
            tvEmpty.setVisibility(View.GONE);
        } else {
            iv.setImageDrawable(null);
            iv.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
        }
    }

    private String getDraftKey() {
        if (idActa > 0) {
            return "draft_acta_edit_" + idActa;
        }
        return "draft_acta_new_" + idTipoActa;
    }

    private void confirmarSalida() {
        if (!formularioListo || actaGuardada) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("¿Salir del acta?")
                .setMessage("Puedes guardar un borrador local para continuar diligenciando después, o descartar los cambios actuales.")
                .setPositiveButton("Guardar borrador y salir", (d, w) -> {
                    guardarBorrador();
                    Toast.makeText(this, "Borrador guardado.", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Descartar cambios", (d, w) -> {
                    actaGuardada = true;
                    limpiarBorrador();
                    finish();
                })
                .setNeutralButton("Seguir editando", (d, w) -> d.dismiss())
                .show();
    }

    private void guardarBorrador() {
        if (actaGuardada || !formularioListo || isFinishing()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed()) return;
        try {
            JSONObject borrador = construirPayload(true);
            SharedPreferences draftPrefs = getSharedPreferences(PREFS_DRAFT_ACTAS, MODE_PRIVATE);
            String draftKey = getDraftKey();
            draftPrefs.edit()
                    .putString(draftKey, borrador.toString())
                    .putLong(draftKey + "_timestamp", System.currentTimeMillis())
                    .commit();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private JSONObject cargarBorrador() {
        try {
            SharedPreferences draftPrefs = getSharedPreferences(PREFS_DRAFT_ACTAS, MODE_PRIVATE);
            String draftKey = getDraftKey();
            if (!draftPrefs.contains(draftKey)) return null;

            long draftTime = draftPrefs.getLong(draftKey + "_timestamp", 0L);
            boolean valido = (draftTime > 0L) && ((System.currentTimeMillis() - draftTime) < DRAFT_TTL_MS);
            if (!valido) {
                limpiarBorrador();
                return null;
            }
            String raw = draftPrefs.getString(draftKey, null);
            if (raw == null || raw.isEmpty()) return null;
            return new JSONObject(raw);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void limpiarBorrador() {
        try {
            SharedPreferences draftPrefs = getSharedPreferences(PREFS_DRAFT_ACTAS, MODE_PRIVATE);
            String draftKey = getDraftKey();
            draftPrefs.edit()
                    .remove(draftKey)
                    .remove(draftKey + "_timestamp")
                    .commit();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private JSONObject construirPayload(boolean incluirFilasVacias) throws Exception {
        String asunto = etAsunto != null ? etAsunto.getText().toString().trim() : "";
        String fecha = tvFecha != null ? tvFecha.getText().toString().trim() : "";

        JSONObject datos = new JSONObject();
        for (Map.Entry<String, EditText> entry : camposTextoMap.entrySet()) {
            datos.put(entry.getKey(), entry.getValue().getText().toString());
        }
        for (Map.Entry<String, TextView> entry : camposFechaExtraMap.entrySet()) {
            datos.put(entry.getKey(), entry.getValue().getText().toString().trim());
        }
        if (esquemaActual.optBoolean("usa_colaborador_cabecera", false)) {
            datos.put("quien_realiza", selectedQuienNombre);
            datos.put("cargo_colaborador", etCargoColaborador != null ? etCargoColaborador.getText().toString().trim() : "");
        }

        JSONObject tablasJson = new JSONObject();
        for (Map.Entry<String, List<TablaRowHolder>> entry : tablasMap.entrySet()) {
            JSONArray arr = new JSONArray();
            for (TablaRowHolder row : entry.getValue()) {
                JSONObject df = new JSONObject();
                boolean tieneContenido = (row.idempleado != null && row.idempleado > 0)
                        || (row.firmaData != null && !row.firmaData.isEmpty());

                for (Map.Entry<String, View> cw : row.colWidgets.entrySet()) {
                    String val = extractWidgetValue(cw.getValue());
                    df.put(cw.getKey(), val);
                    if (!val.trim().isEmpty() && !"Si".equals(val) && !"En proceso".equals(val)) {
                        tieneContenido = true;
                    }
                }

                if (incluirFilasVacias || tieneContenido) {
                    JSONObject rowObj = new JSONObject();
                    if (row.idfila > 0) rowObj.put("idfila", row.idfila);
                    if (row.idempleado != null && row.idempleado > 0) {
                        rowObj.put("idempleado", row.idempleado);
                    } else {
                        rowObj.put("idempleado", JSONObject.NULL);
                    }
                    rowObj.put("datos", df);
                    rowObj.put("firma", row.firmaData != null ? row.firmaData : "");
                    arr.put(rowObj);
                }
            }
            tablasJson.put(entry.getKey(), arr);
        }

        JSONArray firmasArr = new JSONArray();
        for (FirmaSlotHolder slot : firmasSlots) {
            JSONObject fObj = new JSONObject();
            fObj.put("clave_rol", slot.claveRol);
            fObj.put("etiqueta_rol", slot.etiquetaRol);
            if (slot.idempleado != null && slot.idempleado > 0) {
                fObj.put("idempleado", slot.idempleado);
            } else {
                fObj.put("idempleado", JSONObject.NULL);
            }
            fObj.put("nombre_firmante", slot.etNombre.getText().toString().trim());
            fObj.put("cargo_firmante", slot.etCargo.getText().toString().trim());
            fObj.put("firma", slot.firmaData != null ? slot.firmaData : "");
            firmasArr.put(fObj);
        }

        JSONObject payload = new JSONObject();
        if (idActa > 0) payload.put("idacta", idActa);
        payload.put("idtipoacta", idTipoActa);
        payload.put("idempleado_crea", selectedQuienId);
        if (selectedColaboradorId != null && selectedColaboradorId > 0) {
            payload.put("idempleado_colaborador", selectedColaboradorId);
        } else {
            payload.put("idempleado_colaborador", JSONObject.NULL);
        }

        TiendaOption tSel = spTienda != null && spTienda.getSelectedItem() instanceof TiendaOption
                ? (TiendaOption) spTienda.getSelectedItem() : null;
        if (tSel != null && tSel.idtienda != null) {
            payload.put("idtienda", tSel.idtienda);
        } else {
            payload.put("idtienda", JSONObject.NULL);
        }

        payload.put("lugar", etLugar != null ? etLugar.getText().toString().trim() : "");
        payload.put("fecha_acta", fecha);
        payload.put("hora_inicio", tvHoraInicio != null ? tvHoraInicio.getText().toString().trim() : "");
        payload.put("hora_fin", tvHoraFin != null ? tvHoraFin.getText().toString().trim() : "");

        String subtipo = "";
        if (rgSubtipo != null && rgSubtipo.getCheckedRadioButtonId() != -1) {
            RadioButton rb = rgSubtipo.findViewById(rgSubtipo.getCheckedRadioButtonId());
            if (rb != null) subtipo = rb.getText().toString();
        }
        payload.put("subtipo", subtipo);
        payload.put("asunto", asunto);
        payload.put("estado", spEstado.getSelectedItem() != null ? spEstado.getSelectedItem().toString() : "En Seguimiento");
        payload.put("origen", "AppOperaciones");
        payload.put("datos", datos);
        payload.put("tablas", tablasJson);
        payload.put("firmas", firmasArr);
        return payload;
    }

    private void guardarActa() {
        String asunto = etAsunto != null ? etAsunto.getText().toString().trim() : "";
        String fecha = tvFecha != null ? tvFecha.getText().toString().trim() : "";
        if (asunto.isEmpty()) {
            Toast.makeText(this, "Por favor diligencie el asunto o propósito del acta.", Toast.LENGTH_LONG).show();
            return;
        }
        if (fecha.isEmpty()) {
            Toast.makeText(this, "Por favor seleccione la fecha del acta.", Toast.LENGTH_LONG).show();
            return;
        }

        try {
            JSONObject payload = construirPayload(false);

            pbLoading.setVisibility(View.VISIBLE);
            btnGuardar.setEnabled(false);

            ActasApiClient.guardarActa(payload, new ActasApiClient.ApiCallback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    pbLoading.setVisibility(View.GONE);
                    btnGuardar.setEnabled(true);
                    actaGuardada = true;
                    limpiarBorrador();
                    new AlertDialog.Builder(ActaFormularioActivity.this)
                            .setTitle("Acta guardada")
                            .setMessage(data.optString("message", "Acta guardada correctamente."))
                            .setCancelable(false)
                            .setPositiveButton("Aceptar", (d, w) -> {
                                setResult(Activity.RESULT_OK);
                                finish();
                            })
                            .show();
                }

                @Override
                public void onError(String message) {
                    pbLoading.setVisibility(View.GONE);
                    btnGuardar.setEnabled(true);
                    actaGuardada = false;
                    Toast.makeText(ActaFormularioActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        } catch (Exception e) {
            Toast.makeText(this, "Error preparando datos: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private String extractWidgetValue(View v) {
        if (v instanceof EditText) {
            return ((EditText) v).getText().toString();
        }
        if (v instanceof TextView) {
            return ((TextView) v).getText().toString().trim();
        }
        if (v instanceof Spinner) {
            Object sel = ((Spinner) v).getSelectedItem();
            return sel != null ? sel.toString() : "";
        }
        if (v instanceof RadioGroup) {
            RadioGroup rg = (RadioGroup) v;
            int id = rg.getCheckedRadioButtonId();
            if (id != -1) {
                RadioButton rb = rg.findViewById(id);
                if (rb != null) return rb.getText().toString();
            }
        }
        return "";
    }

    private LinearLayout addSectionCard(String title) {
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

    private void addGuideBox(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12f);
        tv.setTextColor(0xFF334155);
        tv.setBackgroundColor(0xFFEFF6FF);
        tv.setPadding(dp(10), dp(7), dp(10), dp(7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        parent.addView(tv, lp);
    }

    private void addLabel(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(0xFF334155);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        lp.bottomMargin = dp(3);
        parent.addView(tv, lp);
    }

    private EditText addEditText(LinearLayout parent, String initialVal, String hint, boolean multiline) {
        EditText et = new EditText(this);
        et.setText(initialVal != null ? initialVal : "");
        et.setHint(hint != null ? hint : "");
        et.setTextSize(13.5f);
        et.setBackgroundResource(R.drawable.bg_signature_box);
        et.setPadding(dp(10), dp(8), dp(10), dp(8));
        if (multiline) {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            et.setGravity(Gravity.TOP | Gravity.START);
        } else {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        }
        parent.addView(et, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return et;
    }

    private TextView addPickerBox(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text != null ? text : "");
        tv.setTextSize(13.5f);
        tv.setTextColor(0xFF1E293B);
        tv.setBackgroundResource(R.drawable.bg_signature_box);
        tv.setPadding(dp(10), dp(10), dp(10), dp(10));
        parent.addView(tv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return tv;
    }

    private void setSpinnerSelection(Spinner sp, String val) {
        if (sp == null || val == null) return;
        for (int i = 0; i < sp.getCount(); i++) {
            if (val.equalsIgnoreCase(String.valueOf(sp.getItemAtPosition(i)))) {
                sp.setSelection(i, false);
                return;
            }
        }
    }

    private int dp(int val) {
        return ActasUiHelper.dp(this, val);
    }
}
