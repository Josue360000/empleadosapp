package com.example.empleadosapp.adaptadores;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.empleadosapp.modelos.Empleado;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.example.empleadosapp.R;

import java.util.List;

public class EmpleadoAdapter extends RecyclerView.Adapter<EmpleadoAdapter.EmpleadoViewHolder> {

    private List<Empleado> listaEmpleados;
    private Context context;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Empleado empleado);
    }

    public EmpleadoAdapter(List<Empleado> listaEmpleados, Context context, OnItemClickListener listener) {
        this.listaEmpleados = listaEmpleados;
        this.context = context;
        this.listener = listener;
    }

    @NonNull
    @Override
    public EmpleadoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_empleado, parent, false);
        return new EmpleadoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EmpleadoViewHolder holder, int position) {
        Empleado empleado = listaEmpleados.get(position);
        holder.tvNombre.setText(empleado.getNombre() + " " + empleado.getApellido());
        holder.tvPuesto.setText(empleado.getPuesto());
        holder.tvDepto.setText(empleado.getDepartamento());

        holder.itemView.setOnClickListener(v -> {
            listener.onItemClick(empleado);
        });

        holder.itemView.setOnLongClickListener(v -> {
            String uidActual = FirebaseAuth.getInstance().getCurrentUser().getUid();
            if (empleado.getUidCreador().equals(uidActual)) {
                mostrarDialogoEliminar(empleado);
            } else {
                Toast.makeText(context, "No puedes eliminar un registro ajeno", Toast.LENGTH_SHORT).show();
            }
            return true;
        });
    }

    private void mostrarDialogoEliminar(Empleado empleado) {
        new AlertDialog.Builder(context)
                .setTitle("Eliminar")
                .setMessage("Deseas eliminar a " + empleado.getNombre() + "?")
                .setPositiveButton("Si", (dialog, which) -> {
                    DatabaseReference ref = FirebaseDatabase.getInstance().getReference("empleados").child(empleado.getId());
                    ref.removeValue().addOnSuccessListener(aVoid -> {
                        Toast.makeText(context, "Empleado eliminado", Toast.LENGTH_SHORT).show();
                    });
                })
                .setNegativeButton("No", null)
                .show();
    }

    @Override
    public int getItemCount() {
        return listaEmpleados.size();
    }

    public static class EmpleadoViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvPuesto, tvDepto;

        public EmpleadoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombreItem);
            tvPuesto = itemView.findViewById(R.id.tvPuestoItem);
            tvDepto = itemView.findViewById(R.id.tvDeptoItem);
        }
    }
}