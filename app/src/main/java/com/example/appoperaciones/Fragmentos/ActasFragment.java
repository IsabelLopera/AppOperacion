package com.example.appoperaciones.Fragmentos;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appoperaciones.ActaDetalleActivity;
import com.example.appoperaciones.ActaFormularioActivity;
import com.example.appoperaciones.Adaptadores.RecyclerActasAdapter;
import com.example.appoperaciones.Clases.ActasCatalogos;
import com.example.appoperaciones.Clases.ActasCatalogos.TiendaItem;
import com.example.appoperaciones.Clases.ActasCatalogos.TipoActaItem;
import com.example.appoperaciones.Clases.ActasUiHelper;
import com.example.appoperaciones.R;
import com.example.appoperaciones.Servicios.ActasApiClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Fragmento principal del módulo de Actas y Formatos Digitales en AppOperaciones.
 */
public class ActasFragment extends Fragment {

    private TextView tvFechaIni, tvFechaFin, tvContador, tvVacio;
    private Spinner spTipo, spTienda, spEstado;
    private Button btnBuscar, btnNuevaActa;
    private ProgressBar pbLoading;
    private RecyclerView rvActas;
    private RecyclerActasAdapter adapter;

    private final List<TipoActaItem> filtroTipos = new ArrayList<>();
    private final List<TiendaFilterOption> filtroTiendas = new ArrayList<>();

    private ActivityResultLauncher<Intent> actaLauncher;

    private static class TiendaFilterOption {
        final Integer idtienda; // null = Todas
        final String nombre;

        TiendaFilterOption(Integer idtienda, String nombre) {
            this.idtienda = idtienda;
            this.nombre = nombre;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        actaLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        consultarActas();
                    }
                }
        );
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_actas, container, false);

        tvFechaIni = view.findViewById(R.id.tv_filtro_fecha_inicio);
        tvFechaFin = view.findViewById(R.id.tv_filtro_fecha_fin);
        tvContador = view.findViewById(R.id.tv_actas_contador);
        tvVacio = view.findViewById(R.id.tv_actas_vacio);
        spTipo = view.findViewById(R.id.sp_filtro_tipo);
        spTienda = view.findViewById(R.id.sp_filtro_tienda);
        spEstado = view.findViewById(R.id.sp_filtro_estado);
        btnBuscar = view.findViewById(R.id.btn_buscar_actas);
        btnNuevaActa = view.findViewById(R.id.btn_nueva_acta);
        pbLoading = view.findViewById(R.id.pb_actas_loading);
        rvActas = view.findViewById(R.id.rv_actas);

        rvActas.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new RecyclerActasAdapter(new RecyclerActasAdapter.OnActaActionListener() {
            @Override
            public void onVerActa(JSONObject acta) {
                Intent i = new Intent(getContext(), ActaDetalleActivity.class);
                i.putExtra(ActaDetalleActivity.EXTRA_IDACTA, acta.optInt("idacta", 0));
                actaLauncher.launch(i);
            }

            @Override
            public void onEditarActa(JSONObject acta) {
                Intent i = new Intent(getContext(), ActaFormularioActivity.class);
                i.putExtra(ActaFormularioActivity.EXTRA_IDACTA, acta.optInt("idacta", 0));
                i.putExtra(ActaFormularioActivity.EXTRA_IDTIPOACTA, acta.optInt("idtipoacta", 0));
                actaLauncher.launch(i);
            }
        });
        rvActas.setAdapter(adapter);

        initFechasYEstado();

        tvFechaIni.setOnClickListener(v -> ActasUiHelper.showDatePicker(requireContext(), tvFechaIni.getText().toString(),
                val -> tvFechaIni.setText(val)));
        tvFechaFin.setOnClickListener(v -> ActasUiHelper.showDatePicker(requireContext(), tvFechaFin.getText().toString(),
                val -> tvFechaFin.setText(val)));

        btnBuscar.setOnClickListener(v -> consultarActas());
        btnNuevaActa.setOnClickListener(v -> abrirSelectorTipoNuevaActa());

        cargarCatalogosYActas();
        return view;
    }

    private void initFechasYEstado() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        Calendar calFin = Calendar.getInstance();
        Calendar calIni = Calendar.getInstance();
        calIni.add(Calendar.DAY_OF_MONTH, -30);
        tvFechaIni.setText(sdf.format(calIni.getTime()));
        tvFechaFin.setText(sdf.format(calFin.getTime()));

        String[] estados = {"Todos", "Borrador", "En Seguimiento", "Firmada", "Cerrada"};
        ArrayAdapter<String> estadoAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, estados);
        estadoAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spEstado.setAdapter(estadoAdapter);
    }

    private void cargarCatalogosYActas() {
        // 1. Pintar filtros inmediatamente desde caché local si existe
        if (ActasCatalogos.getInstance().loadFromPrefs(getContext())) {
            poblarSpinnersFiltro();
        }
        // 2. Cargar listado y refrescar catálogos en paralelo (sin bloquear el listado)
        consultarActas();

        ActasApiClient.obtenerTiposYCatalogos(new ActasApiClient.ApiCallback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                ActasCatalogos.getInstance().updateFromResponse(data);
                ActasCatalogos.getInstance().saveToPrefs(getContext(), data);
                poblarSpinnersFiltro();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                if (!ActasCatalogos.getInstance().isReady()) {
                    Toast.makeText(getContext(), "Catálogos: " + message, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void poblarSpinnersFiltro() {
        ActasCatalogos cache = ActasCatalogos.getInstance();

        filtroTipos.clear();
        try {
            JSONObject allObj = new JSONObject();
            allObj.put("idtipoacta", 0);
            allObj.put("nombre", "Todos los formatos");
            filtroTipos.add(new TipoActaItem(allObj));
        } catch (Exception ignored) {}
        filtroTipos.addAll(cache.getTipos());
        ArrayAdapter<TipoActaItem> tipoAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, filtroTipos);
        tipoAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTipo.setAdapter(tipoAdapter);

        filtroTiendas.clear();
        filtroTiendas.add(new TiendaFilterOption(null, "Todas las sedes"));
        for (TiendaItem t : cache.getTiendas()) {
            filtroTiendas.add(new TiendaFilterOption(t.idtienda, t.nombre));
        }
        ArrayAdapter<TiendaFilterOption> tiendaAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, filtroTiendas);
        tiendaAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTienda.setAdapter(tiendaAdapter);
    }

    private void consultarActas() {
        if (!isAdded()) return;
        pbLoading.setVisibility(View.VISIBLE);
        tvVacio.setVisibility(View.GONE);

        String fIni = tvFechaIni.getText().toString().trim();
        String fFin = tvFechaFin.getText().toString().trim();
        Integer idTipo = null;
        if (spTipo.getSelectedItem() instanceof TipoActaItem) {
            int tid = ((TipoActaItem) spTipo.getSelectedItem()).idtipoacta;
            if (tid > 0) idTipo = tid;
        }
        Integer idTienda = null;
        if (spTienda.getSelectedItem() instanceof TiendaFilterOption) {
            idTienda = ((TiendaFilterOption) spTienda.getSelectedItem()).idtienda;
        }
        String estSel = spEstado.getSelectedItem() != null ? spEstado.getSelectedItem().toString() : "Todos";
        String estadoParam = "Todos".equalsIgnoreCase(estSel) ? "TODOS" : estSel;

        ActasApiClient.listarActas(fIni, fFin, idTipo, idTienda, estadoParam, new ActasApiClient.ApiCallback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject resp) {
                if (!isAdded()) return;
                pbLoading.setVisibility(View.GONE);
                JSONArray data = resp != null ? resp.optJSONArray("data") : null;
                boolean esAdminOGh = resp != null && resp.optBoolean("es_admin_gh", false);
                adapter.setItems(data);
                int count = data != null ? data.length() : 0;
                String scopeLabel = esAdminOGh ? " · Acceso total (GH/Admin)" : " · Solo tus actas";
                tvContador.setText(count + (count == 1 ? " registro" : " registros") + scopeLabel);
                tvVacio.setText(esAdminOGh
                        ? "No se encontraron actas en el rango seleccionado."
                        : "No tienes actas creadas por ti en el rango seleccionado.");
                tvVacio.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                pbLoading.setVisibility(View.GONE);
                tvVacio.setText("No se pudo cargar (" + message + "). Toca CONSULTAR para reintentar.");
                tvVacio.setVisibility(View.VISIBLE);
                Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void abrirSelectorTipoNuevaActa() {
        List<TipoActaItem> tipos = ActasCatalogos.getInstance().getTipos();
        if (tipos.isEmpty()) {
            Toast.makeText(getContext(), "Cargando formatos disponibles...", Toast.LENGTH_SHORT).show();
            cargarCatalogosYActas();
            return;
        }
        String[] nombres = new String[tipos.size()];
        for (int i = 0; i < tipos.size(); i++) {
            nombres[i] = tipos.get(i).nombre;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Seleccione el formato de acta")
                .setItems(nombres, (dialog, which) -> {
                    TipoActaItem sel = tipos.get(which);
                    Intent i = new Intent(getContext(), ActaFormularioActivity.class);
                    i.putExtra(ActaFormularioActivity.EXTRA_IDACTA, 0);
                    i.putExtra(ActaFormularioActivity.EXTRA_IDTIPOACTA, sel.idtipoacta);
                    actaLauncher.launch(i);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
