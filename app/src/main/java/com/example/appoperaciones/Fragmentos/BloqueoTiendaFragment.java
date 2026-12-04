package com.example.appoperaciones.Fragmentos;

import android.content.DialogInterface;
import android.os.Bundle;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.appoperaciones.Clases.Tienda;
import com.example.appoperaciones.R;
import com.example.appoperaciones.Servicios.CRUDTiempoPedido;
import com.example.appoperaciones.Servicios.CRUDTiendaBloqueada;
import com.example.appoperaciones.Servicios.GetTiendas;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.ExecutionException;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link BloqueoTiendaFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class BloqueoTiendaFragment extends Fragment {

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    int value_idtienda = 0;
    String value_evento;
    public EditText observacion;
    LinearLayout opciones_bloq;
    String value_motivo = "";
    String value_Desbloqueo = "";
    String value_Observacion = "";
    Spinner spinner_tiendas;
    Spinner spinner_motivo;
    Spinner spinner_Desbloqueo;
    Spinner spinner_evento;
    CheckBox chkCanalTodos;
    CheckBox chkCanalBot;
    CheckBox chkCanalTiendaVirtual;
    CheckBox chkCanalCallCenter;
    CheckBox chkCanalPos;
    public BloqueoTiendaFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment BloqueoTiendaFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static BloqueoTiendaFragment newInstance(String param1, String param2) {
        BloqueoTiendaFragment fragment = new BloqueoTiendaFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }
    }



    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_bloqueo_tienda, container, false);
        observacion=  view.findViewById(R.id.observacion);
        Button guardar_cambios=  view.findViewById(R.id.guardar);
        opciones_bloq = view.findViewById(R.id.opciones_bloq);
        spinner_evento = view.findViewById(R.id.tipoevento);
        spinner_tiendas = view.findViewById(R.id.tiendas);
        MostrarDatos(spinner_evento.getSelectedItem().toString());
        spinner_evento.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l) {
                String evento =adapterView.getSelectedItem().toString();
                if(evento.equals("Desbloquear")){
                    opciones_bloq.setVisibility(View.GONE);
                }else{
                    opciones_bloq.setVisibility(View.VISIBLE);
                }
                MostrarDatos(evento);
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {

            }
        });


        spinner_motivo = view.findViewById(R.id.motivo);
        spinner_Desbloqueo = view.findViewById(R.id.Desbloqueo);
        spinner_Desbloqueo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l) {
                value_Desbloqueo = adapterView.getSelectedItem().toString();
                switch (value_Desbloqueo){

                    case "15 minutos" :
                        value_Desbloqueo = "15";
                        break;
                    case "20 minutos" :
                        value_Desbloqueo = "20";
                        break;
                    case "30 minutos" :
                        value_Desbloqueo = "30";
                        break;
                }

            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {

            }
        });

        chkCanalTodos = view.findViewById(R.id.chk_canal_todos);
        chkCanalBot = view.findViewById(R.id.chk_canal_bot);
        chkCanalTiendaVirtual = view.findViewById(R.id.chk_canal_tienda_virtual);
        chkCanalCallCenter = view.findViewById(R.id.chk_canal_call_center);
        chkCanalPos = view.findViewById(R.id.chk_canal_pos);

        chkCanalTodos.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean isChecked) {
                if (isChecked) {
                    chkCanalBot.setChecked(true);
                    chkCanalBot.setEnabled(false);
                    chkCanalTiendaVirtual.setChecked(true);
                    chkCanalTiendaVirtual.setEnabled(false);
                    chkCanalCallCenter.setChecked(true);
                    chkCanalCallCenter.setEnabled(false);
                    chkCanalPos.setChecked(true);
                    chkCanalPos.setEnabled(false);
                } else {
                    chkCanalBot.setEnabled(true);
                    chkCanalTiendaVirtual.setEnabled(true);
                    chkCanalCallCenter.setEnabled(true);
                    chkCanalPos.setEnabled(true);
                }
            }
        });

        guardar_cambios.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                    value_evento = spinner_evento.getSelectedItem().toString();
                    AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
                    builder.setTitle("Confirmar");
                    builder.setMessage("¿Esta seguro de realizar esta acción?");
                    builder.setPositiveButton("Aceptar", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialogInterface, int i) {
                            final android.content.Context appCtx = getContext() != null ? getContext().getApplicationContext() : null;
                            if (appCtx == null) return;
                            Tienda item = (Tienda) spinner_tiendas.getSelectedItem();
                            final int idTiendaSel = item.getId();
                            final String nombreTienda = item.getNombre();
                            final String motivoSel = spinner_motivo.getSelectedItem().toString();
                            final String obsTexto = observacion.getText().toString();
                            final String eventoSel = value_evento;
                            final String idoperacion = eventoSel.equals("Bloquear") ? "1" : "3";
                            final String canalesParam = eventoSel.equals("Bloquear") ? obtenerCanalesSeleccionados() : "TODOS";
                            final String desbloqueoVal = value_Desbloqueo;

                            android.os.AsyncTask.THREAD_POOL_EXECUTOR.execute(() -> {
                                try {
                                    final String resp = new CRUDTiendaBloqueada(appCtx)
                                            .executeOnExecutor(android.os.AsyncTask.THREAD_POOL_EXECUTOR,
                                                    idoperacion, String.valueOf(idTiendaSel), obsTexto, motivoSel, desbloqueoVal, canalesParam)
                                            .get();
                                    if (getActivity() != null) {
                                        getActivity().runOnUiThread(() -> {
                                            if (!isAdded() || getContext() == null) return;
                                            try {
                                                if (isJSONArrayValid(resp)) {
                                                    String json = new JSONArray(resp).getJSONObject(0).getString("resultado");
                                                    if (json.equals("exitoso")) {
                                                        Toast.makeText(getContext(), "Cambio exitoso en tienda " + nombreTienda, Toast.LENGTH_LONG).show();
                                                    } else {
                                                        Toast.makeText(getContext(), "Problemas al realizar el cambio." + resp, Toast.LENGTH_LONG).show();
                                                    }
                                                } else {
                                                    Toast.makeText(getContext(), "Error en el servicio", Toast.LENGTH_LONG).show();
                                                }
                                            } catch (JSONException e) {
                                                Toast.makeText(getContext(), "Error en el servicio", Toast.LENGTH_LONG).show();
                                            }
                                            observacion.setText("");
                                            spinner_motivo.setSelection(0);
                                            chkCanalTodos.setChecked(true);
                                            MostrarDatos(eventoSel);
                                        });
                                    }
                                } catch (Exception e) {
                                    if (getActivity() != null) {
                                        getActivity().runOnUiThread(() -> {
                                            if (isAdded() && getContext() != null) {
                                                Toast.makeText(getContext(), "Error en el servicio", Toast.LENGTH_LONG).show();
                                            }
                                        });
                                    }
                                }
                            });
                        }
                    });
                    builder.setNegativeButton("Cancelar",null);
                if (value_evento.equals("Bloquear")) {
                    if(!spinner_tiendas.getSelectedItem().toString().equals("Seleccionar") && !spinner_motivo.getSelectedItem().equals("Seleccionar")){
                        String canalesVal = obtenerCanalesSeleccionados();
                        if (canalesVal.isEmpty()) {
                            Toast.makeText(getContext(),"Debes seleccionar al menos un canal a bloquear",Toast.LENGTH_LONG).show();
                            return;
                        }
                        builder.show();

                    }else{
                        Toast.makeText(getContext(),"Debes seleccionar alguna de las opciones",Toast.LENGTH_LONG).show();
                    }

                }else{

                    if(!spinner_tiendas.getSelectedItem().toString().equals("Seleccionar")){
                        builder.show();
                    }else{
                            Toast.makeText(getContext(),"Debes seleccionar alguna de las opciones",Toast.LENGTH_LONG).show();
                    }
                }


            }
        });
        return view;
    }

    private String obtenerCanalesSeleccionados() {
        if (chkCanalTodos != null && chkCanalTodos.isChecked()) {
            return "TODOS";
        }
        ArrayList<String> canales = new ArrayList<>();
        if (chkCanalBot != null && chkCanalBot.isChecked()) canales.add("BOT");
        if (chkCanalTiendaVirtual != null && chkCanalTiendaVirtual.isChecked()) canales.add("TIENDA_VIRTUAL");
        if (chkCanalCallCenter != null && chkCanalCallCenter.isChecked()) canales.add("CALL_CENTER");
        if (chkCanalPos != null && chkCanalPos.isChecked()) canales.add("POS");

        if (canales.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < canales.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(canales.get(i));
        }
        return sb.toString();
    }

    public ArrayList<Tienda> MostrarDatos(String evento){
        ArrayList<Tienda> lista = new ArrayList<>();
        lista.add(new Tienda(0,"Seleccionar"));
        ArrayAdapter<Tienda> dataAdapter = new ArrayAdapter<Tienda>(getContext(),android.R.layout.simple_spinner_item,lista);
        dataAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner_tiendas.setAdapter(dataAdapter);

        final android.content.Context appCtx = getContext() != null ? getContext().getApplicationContext() : null;
        if (appCtx == null) return lista;
        android.os.AsyncTask.THREAD_POOL_EXECUTOR.execute(() -> {
            try {
                String resp = new CRUDTiempoPedido(appCtx)
                        .executeOnExecutor(android.os.AsyncTask.THREAD_POOL_EXECUTOR).get();
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (!isAdded()) return;
                        if(isJSONArrayValid(resp)){
                            try {
                                JSONArray lista_obtenida = new JSONArray(resp);
                                for(int i = 0; lista_obtenida.length()> i; i++){
                                    JSONObject jsonObject = lista_obtenida.getJSONObject(i);

                                    String canalesBloq = jsonObject.optString("canales_bloqueados", "");
                                    if(evento.equals("Bloquear")){
                                        if(!canalesBloq.contains("TODOS") && !jsonObject.getString("estado").equals("BLOQUEADA")){
                                            lista.add(new Tienda(jsonObject.getInt("idtienda"),jsonObject.getString("tienda")));
                                        }
                                    }else{
                                        if(!canalesBloq.isEmpty() || jsonObject.getString("estado").equals("BLOQUEADA")){
                                            lista.add(new Tienda(jsonObject.getInt("idtienda"),jsonObject.getString("tienda")));
                                        }
                                    }
                                }
                                dataAdapter.notifyDataSetChanged();
                            } catch (JSONException e) {
                                e.printStackTrace();
                            }
                        } else {
                            if (getContext() != null) {
                                Toast.makeText(getContext(),"Error en el servicio",Toast.LENGTH_LONG).show();
                            }
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        return lista;
    }

    private boolean isJSONArrayValid(String jsonArrayString) {
        try {
            new JSONArray(jsonArrayString);

        } catch (JSONException e) {
            return false;
        }
        return true;
    }

}


