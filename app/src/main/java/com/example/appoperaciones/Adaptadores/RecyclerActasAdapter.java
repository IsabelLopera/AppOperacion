package com.example.appoperaciones.Adaptadores;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.appoperaciones.Clases.ActasUiHelper;
import com.example.appoperaciones.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador de listado de actas digitales para ActasFragment.
 */
public class RecyclerActasAdapter extends RecyclerView.Adapter<RecyclerActasAdapter.ViewHolder> {

    public interface OnActaActionListener {
        void onVerActa(JSONObject acta);
        void onEditarActa(JSONObject acta);
    }

    private final List<JSONObject> items = new ArrayList<>();
    private final OnActaActionListener listener;

    public RecyclerActasAdapter(OnActaActionListener listener) {
        this.listener = listener;
    }

    public void setItems(JSONArray array) {
        items.clear();
        if (array != null) {
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj != null) items.add(obj);
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_acta_registro, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        JSONObject row = items.get(position);
        int idActa = row.optInt("idacta", 0);
        String numStr = row.isNull("numero_acta") ? ("#" + idActa) : ("N° " + row.optInt("numero_acta"));
        h.tvNumero.setText(numStr);

        String estado = row.optString("estado", "En Seguimiento");
        h.tvEstado.setText(estado);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(ActasUiHelper.dp(h.itemView.getContext(), 6));
        bg.setColor(ActasUiHelper.estadoColor(estado));
        h.tvEstado.setBackground(bg);

        String fecha = row.optString("fecha_acta", "");
        String hi = row.optString("hora_inicio", "");
        String hf = row.optString("hora_fin", "");
        if (!hi.isEmpty()) {
            fecha += " (" + hi + (hf.isEmpty() ? "" : "-" + hf) + ")";
        }
        h.tvFecha.setText(fecha);

        String tipoNombre = row.optString("tipo_nombre", "Acta");
        String subtipo = row.optString("subtipo", "");
        h.tvTipo.setText(subtipo.isEmpty() ? tipoNombre : (tipoNombre + " · " + subtipo));

        String asunto = row.optString("asunto", "-");
        h.tvAsunto.setText(asunto);

        String lugar = row.optString("lugar", "");
        String tienda = row.optString("nombre_tienda", "");
        String origen = row.optString("origen", "");
        String locText = "Sede/Lugar: " + (!lugar.isEmpty() ? lugar : (tienda.isEmpty() ? "-" : tienda));
        if (!origen.isEmpty()) {
            locText += "  [" + origen + "]";
        }
        h.tvLugar.setText(locText);

        StringBuilder respSb = new StringBuilder();
        respSb.append("Elaboró: ").append(row.optString("nombre_crea", "Sistema"));
        String colab = row.optString("nombre_colaborador", "");
        if (!colab.isEmpty()) {
            respSb.append("  |  Colaborador: ").append(colab);
        }
        h.tvResponsables.setText(respSb.toString());

        int firmasTot = row.optInt("firmas_fijas_total", 0);
        int firmasOk = row.optInt("firmas_fijas_ok", 0);
        int asisTot = row.optInt("asistencias_total", 0);
        int asisFirm = row.optInt("asistencias_firmadas", 0);
        int compTot = row.optInt("compromisos_total", 0);

        List<String> badges = new ArrayList<>();
        if (firmasTot > 0) {
            badges.add("Firmas: " + firmasOk + "/" + firmasTot);
        }
        if (asisTot > 0) {
            badges.add("Asistentes: " + asisTot + " (" + asisFirm + " firm.)");
        }
        if (compTot > 0) {
            badges.add("Compromisos: " + compTot);
        }
        h.tvResumenFirmas.setText(badges.isEmpty() ? "Registro digital" : android.text.TextUtils.join(" · ", badges));

        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onVerActa(row);
        });
        h.btnVer.setOnClickListener(v -> {
            if (listener != null) listener.onVerActa(row);
        });
        h.btnEditar.setOnClickListener(v -> {
            if (listener != null) listener.onEditarActa(row);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvNumero, tvEstado, tvFecha, tvTipo, tvAsunto, tvLugar, tvResponsables, tvResumenFirmas;
        final Button btnVer, btnEditar;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNumero = itemView.findViewById(R.id.tv_acta_numero);
            tvEstado = itemView.findViewById(R.id.tv_acta_estado);
            tvFecha = itemView.findViewById(R.id.tv_acta_fecha);
            tvTipo = itemView.findViewById(R.id.tv_acta_tipo);
            tvAsunto = itemView.findViewById(R.id.tv_acta_asunto);
            tvLugar = itemView.findViewById(R.id.tv_acta_lugar);
            tvResponsables = itemView.findViewById(R.id.tv_acta_responsables);
            tvResumenFirmas = itemView.findViewById(R.id.tv_acta_resumen_firmas);
            btnVer = itemView.findViewById(R.id.btn_acta_ver);
            btnEditar = itemView.findViewById(R.id.btn_acta_editar);
        }
    }
}
