package com.example.appoperaciones.Fragmentos;

import android.app.DatePickerDialog;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.appoperaciones.Adaptadores.RecyclerBloqueos;
import com.example.appoperaciones.Adaptadores.RecyclerEgresos;
import com.example.appoperaciones.Clases.Tienda;
import com.example.appoperaciones.R;
import com.example.appoperaciones.Servicios.CRUDTiempoPedido;
import com.example.appoperaciones.Servicios.ConsultarBloqueosTienda;
import com.example.appoperaciones.Servicios.ObtenerEgresosServicio;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link ConsultaBloqueosFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class ConsultaBloqueosFragment extends Fragment {

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;
    Spinner spinner_tiendas;
    EditText fecha;
    RecyclerView recyclerView;

    public ConsultaBloqueosFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment ConsultaBloqueosFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static ConsultaBloqueosFragment newInstance(String param1, String param2) {
        ConsultaBloqueosFragment fragment = new ConsultaBloqueosFragment();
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
        View view = inflater.inflate(R.layout.fragment_consulta_bloqueos, container, false);
        final Calendar calendario = Calendar.getInstance();
        int año = calendario.get(Calendar.YEAR);
        int mes = calendario.get(Calendar.MONTH);
        int dia = calendario.get(Calendar.DAY_OF_MONTH);
        recyclerView = view.findViewById(R.id.recyclerview);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext(),LinearLayoutManager.VERTICAL,false));
        spinner_tiendas = view.findViewById(R.id.tienda);
        MostrarDatos();
        fecha = view.findViewById(R.id.fecha);
        Button consultar = view.findViewById(R.id.consultar);
        fecha.setInputType(InputType.TYPE_NULL);
        String format_fecha = String.format(Locale.getDefault(), "%02d-%02d-%02d", año,(mes+1),dia);
        fecha.setText(format_fecha);
        fecha.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                //String[] get_fecha = fecha.getText().toString().split("/");
                ;
                DatePickerDialog.OnDateSetListener listenerDeDatePicker = new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int año, int mes, int diaDelMes) {
                        String format_fecha = String.format(Locale.getDefault(), "%02d-%02d-%02d", año,(mes+1),diaDelMes);
                        fecha.setText(format_fecha);
                    }
                };

                DatePickerDialog dialogoFecha = new DatePickerDialog(getContext(), listenerDeDatePicker, año,mes, dia);
                dialogoFecha.show();


            }
        });

        consultar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                final String valueFecha = fecha.getText().toString();
                Tienda item = (Tienda) spinner_tiendas.getSelectedItem();
                if (item == null || item.toString().equals("Seleccionar")) {
                    Toast.makeText(getContext(), "Debes seleccionar alguna de las opciones", Toast.LENGTH_LONG).show();
                    return;
                }
                final int idtienda = item.getId();
                final android.content.Context appCtx = getContext() != null ? getContext().getApplicationContext() : null;
                if (appCtx == null) return;

                consultar.setEnabled(false);
                android.os.AsyncTask.THREAD_POOL_EXECUTOR.execute(() -> {
                    try {
                        final String resp = new ConsultarBloqueosTienda(appCtx)
                                .executeOnExecutor(android.os.AsyncTask.THREAD_POOL_EXECUTOR, valueFecha, String.valueOf(idtienda))
                                .get();
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                consultar.setEnabled(true);
                                if (!isAdded() || getContext() == null) return;
                                try {
                                    if (isJSONArrayValid(resp)) {
                                        JSONArray jsonArray = new JSONArray(resp);
                                        ArrayList<JSONObject> nuevaLista = new ArrayList<>();
                                        for (int i = 0; i < jsonArray.length(); i++) {
                                            nuevaLista.add(jsonArray.getJSONObject(i));
                                        }
                                        if (!nuevaLista.isEmpty()) {
                                            RecyclerBloqueos recyclerBloqueos = new RecyclerBloqueos(nuevaLista, getContext(), idtienda, valueFecha);
                                            recyclerView.setAdapter(recyclerBloqueos);
                                        } else {
                                            Toast.makeText(getContext(), "No se encontraron datos", Toast.LENGTH_LONG).show();
                                        }
                                    } else {
                                        Toast.makeText(getContext(), "Error en el servicio", Toast.LENGTH_LONG).show();
                                    }
                                } catch (JSONException e) {
                                    Toast.makeText(getContext(), "Error en el servicio", Toast.LENGTH_LONG).show();
                                }
                            });
                        }
                    } catch (Exception e) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                consultar.setEnabled(true);
                                if (isAdded() && getContext() != null) {
                                    Toast.makeText(getContext(), "Error en el servicio", Toast.LENGTH_LONG).show();
                                }
                            });
                        }
                    }
                });
            }
        });
        // Inflate the layout for this fragment
        return view;
    }

    public ArrayList<Tienda> MostrarDatos(){
        com.example.appoperaciones.Clases.TiendasAsyncHelper.cargarTiendasEnSpinner(this, spinner_tiendas, "Seleccionar");
        return new ArrayList<>();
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