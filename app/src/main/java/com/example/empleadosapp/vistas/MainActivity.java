package com.example.empleadosapp.vistas;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.empleadosapp.adaptadores.EmpleadoAdapter;
import com.example.empleadosapp.modelos.Empleado;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.crashlytics.FirebaseCrashlytics;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.messaging.FirebaseMessaging;
import com.example.empleadosapp.R;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText etNombre, etApellido, etPuesto, etDepartamento, etCorreo, etTelefono, etSalario, etFechaIngreso;
    private Button btnGuardar, btnCerrarSesion, btnErrorTest;
    private RecyclerView recyclerView;
    private EmpleadoAdapter adapter;
    private List<Empleado> listaEmpleados;
    private DatabaseReference databaseReference;
    private String idEmpleadoEditar = null;
    private FirebaseAuth mAuth;
    private String uidActual;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        uidActual = user.getUid();

        FirebaseCrashlytics.getInstance().setUserId(uidActual);
        FirebaseCrashlytics.getInstance().log("Usuario en MainActivity");

        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                String token = task.getResult();
                FirebaseDatabase.getInstance().getReference("usuarios").child(uidActual).child("token").setValue(token);
            }
        });

        etNombre = findViewById(R.id.etNombre);
        etApellido = findViewById(R.id.etApellido);
        etPuesto = findViewById(R.id.etPuesto);
        etDepartamento = findViewById(R.id.etDepartamento);
        etCorreo = findViewById(R.id.etCorreo);
        etTelefono = findViewById(R.id.etTelefono);
        etSalario = findViewById(R.id.etSalario);
        etFechaIngreso = findViewById(R.id.etFechaIngreso);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        btnErrorTest = findViewById(R.id.btnErrorTest);
        recyclerView = findViewById(R.id.recyclerView);

        databaseReference = FirebaseDatabase.getInstance().getReference("empleados");
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        listaEmpleados = new ArrayList<>();

        adapter = new EmpleadoAdapter(listaEmpleados, this, empleado -> cargarDatosParaEditar(empleado));
        recyclerView.setAdapter(adapter);

        btnGuardar.setOnClickListener(v -> guardarOActualizarEmpleado());

        btnCerrarSesion.setOnClickListener(v -> {
            mAuth.signOut();
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        });

        btnErrorTest.setOnClickListener(v -> {
            try {
                throw new RuntimeException("Error de prueba Crashlytics");
            } catch (Exception e) {
                FirebaseCrashlytics.getInstance().recordException(e);
                Toast.makeText(this, "Error registrado", Toast.LENGTH_SHORT).show();
            }
        });

        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                listaEmpleados.clear();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Empleado empleado = dataSnapshot.getValue(Empleado.class);
                    if (empleado != null) {
                        listaEmpleados.add(empleado);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "Error de conexion", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void guardarOActualizarEmpleado() {
        String nombre = etNombre.getText().toString().trim();
        String apellido = etApellido.getText().toString().trim();
        String puesto = etPuesto.getText().toString().trim();
        String departamento = etDepartamento.getText().toString().trim();
        String correo = etCorreo.getText().toString().trim();
        String telefono = etTelefono.getText().toString().trim();
        String salario = etSalario.getText().toString().trim();
        String fecha = etFechaIngreso.getText().toString().trim();

        if (TextUtils.isEmpty(nombre) || TextUtils.isEmpty(apellido) || TextUtils.isEmpty(puesto)) {
            Toast.makeText(this, "Nombre, apellido y puesto son obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        if (idEmpleadoEditar == null) {
            String id = databaseReference.push().getKey();
            Empleado empleado = new Empleado(id, nombre, apellido, puesto, departamento, correo, telefono, salario, fecha, uidActual);
            if (id != null) {
                databaseReference.child(id).setValue(empleado).addOnSuccessListener(aVoid -> {
                    Toast.makeText(MainActivity.this, "Empleado creado", Toast.LENGTH_SHORT).show();
                    limpiarCampos();
                });
            }
        } else {
            Empleado empleado = new Empleado(idEmpleadoEditar, nombre, apellido, puesto, departamento, correo, telefono, salario, fecha, uidActual);
            databaseReference.child(idEmpleadoEditar).setValue(empleado).addOnSuccessListener(aVoid -> {
                Toast.makeText(MainActivity.this, "Empleado actualizado", Toast.LENGTH_SHORT).show();
                limpiarCampos();
            }).addOnFailureListener(e -> {
                FirebaseCrashlytics.getInstance().recordException(e);
                Toast.makeText(MainActivity.this, "No tienes permiso para editar este registro", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void cargarDatosParaEditar(Empleado empleado) {
        if (!empleado.getUidCreador().equals(uidActual)) {
            Toast.makeText(this, "No puedes editar un registro ajeno", Toast.LENGTH_SHORT).show();
            return;
        }
        idEmpleadoEditar = empleado.getId();
        etNombre.setText(empleado.getNombre());
        etApellido.setText(empleado.getApellido());
        etPuesto.setText(empleado.getPuesto());
        etDepartamento.setText(empleado.getDepartamento());
        etCorreo.setText(empleado.getCorreo());
        etTelefono.setText(empleado.getTelefono());
        etSalario.setText(empleado.getSalario());
        etFechaIngreso.setText(empleado.getFechaIngreso());
        btnGuardar.setText("Actualizar");
    }

    private void limpiarCampos() {
        etNombre.setText("");
        etApellido.setText("");
        etPuesto.setText("");
        etDepartamento.setText("");
        etCorreo.setText("");
        etTelefono.setText("");
        etSalario.setText("");
        etFechaIngreso.setText("");
        idEmpleadoEditar = null;
        btnGuardar.setText("Guardar / Actualizar");
    }
}