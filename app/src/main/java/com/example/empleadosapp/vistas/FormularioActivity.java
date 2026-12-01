package com.example.empleadosapp.vistas;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import com.example.empleadosapp.R;
import com.example.empleadosapp.modelos.Empleado;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.crashlytics.FirebaseCrashlytics;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class FormularioActivity extends AppCompatActivity {

    private EditText etNombre, etApellido, etPuesto, etDepartamento, etCorreo, etTelefono, etSalario, etFechaIngreso;
    private Button btnGuardar;
    private DatabaseReference databaseReference;
    private FirebaseAuth mAuth;
    private String uidActual;
    private String idEmpleadoEditar = null;
    private FusedLocationProviderClient fusedLocationClient;
    private double latitudActual = 0.0;
    private double longitudActual = 0.0;

    private String tempNombre, tempApellido, tempPuesto, tempDepartamento, tempCorreo, tempTelefono, tempSalario, tempFecha;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulario);

        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() == null) {
            finish();
            return;
        }
        uidActual = mAuth.getCurrentUser().getUid();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        databaseReference = FirebaseDatabase.getInstance().getReference("empleados");

        etNombre = findViewById(R.id.etNombre);
        etApellido = findViewById(R.id.etApellido);
        etPuesto = findViewById(R.id.etPuesto);
        etDepartamento = findViewById(R.id.etDepartamento);
        etCorreo = findViewById(R.id.etCorreo);
        etTelefono = findViewById(R.id.etTelefono);
        etSalario = findViewById(R.id.etSalario);
        etFechaIngreso = findViewById(R.id.etFechaIngreso);
        btnGuardar = findViewById(R.id.btnGuardar);

        if (getIntent().hasExtra("idEmpleado")) {
            idEmpleadoEditar = getIntent().getStringExtra("idEmpleado");
            btnGuardar.setText("Actualizar");
            cargarDatosEmpleado(idEmpleadoEditar);
        }

        btnGuardar.setOnClickListener(v -> {
            validarYProcesarGuardado();
        });
    }

    private void cargarDatosEmpleado(String id) {
        databaseReference.child(id).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Empleado empleado = snapshot.getValue(Empleado.class);
                if (empleado != null) {
                    etNombre.setText(empleado.getNombre());
                    etApellido.setText(empleado.getApellido());
                    etPuesto.setText(empleado.getPuesto());
                    etDepartamento.setText(empleado.getDepartamento());
                    etCorreo.setText(empleado.getCorreo());
                    etTelefono.setText(empleado.getTelefono());
                    etSalario.setText(empleado.getSalario());
                    etFechaIngreso.setText(empleado.getFechaIngreso());
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(FormularioActivity.this, "Error al cargar datos", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void validarYProcesarGuardado() {
        tempNombre = etNombre.getText().toString().trim();
        tempApellido = etApellido.getText().toString().trim();
        tempPuesto = etPuesto.getText().toString().trim();
        tempDepartamento = etDepartamento.getText().toString().trim();
        tempCorreo = etCorreo.getText().toString().trim();
        tempTelefono = etTelefono.getText().toString().trim();
        tempSalario = etSalario.getText().toString().trim();
        tempFecha = etFechaIngreso.getText().toString().trim();

        if (TextUtils.isEmpty(tempNombre) || TextUtils.isEmpty(tempApellido) || TextUtils.isEmpty(tempPuesto)) {
            Toast.makeText(this, "Nombre, apellido y puesto son obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 100);
            return;
        }

        Toast.makeText(this, "Obteniendo ubicacion...", Toast.LENGTH_SHORT).show();

        fusedLocationClient.getCurrentLocation(com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        latitudActual = location.getLatitude();
                        longitudActual = location.getLongitude();
                    } else {
                        latitudActual = 0.0;
                        longitudActual = 0.0;
                        Toast.makeText(FormularioActivity.this, "GPS no disponible. Usando 0,0", Toast.LENGTH_SHORT).show();
                    }
                    ejecutarGuardadoEnFirebase();
                })
                .addOnFailureListener(e -> {
                    latitudActual = 0.0;
                    longitudActual = 0.0;
                    Toast.makeText(FormularioActivity.this, "Error al obtener GPS. Usando 0,0", Toast.LENGTH_SHORT).show();
                    ejecutarGuardadoEnFirebase();
                });
    }

    private void ejecutarGuardadoEnFirebase() {
        if (idEmpleadoEditar == null) {
            String id = databaseReference.push().getKey();
            Empleado empleado = new Empleado(id, tempNombre, tempApellido, tempPuesto, tempDepartamento, tempCorreo, tempTelefono, tempSalario, tempFecha, uidActual, latitudActual, longitudActual);
            if (id != null) {
                databaseReference.child(id).setValue(empleado).addOnSuccessListener(aVoid -> {
                    Toast.makeText(FormularioActivity.this, "Empleado creado", Toast.LENGTH_SHORT).show();
                    finish();
                });
            }
        } else {
            Empleado empleado = new Empleado(idEmpleadoEditar, tempNombre, tempApellido, tempPuesto, tempDepartamento, tempCorreo, tempTelefono, tempSalario, tempFecha, uidActual, latitudActual, longitudActual);
            databaseReference.child(idEmpleadoEditar).setValue(empleado).addOnSuccessListener(aVoid -> {
                Toast.makeText(FormularioActivity.this, "Empleado actualizado", Toast.LENGTH_SHORT).show();
                finish();
            }).addOnFailureListener(e -> {
                FirebaseCrashlytics.getInstance().recordException(e);
                Toast.makeText(FormularioActivity.this, "No tienes permiso para editar este registro", Toast.LENGTH_SHORT).show();
            });
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                validarYProcesarGuardado();
            } else {
                latitudActual = 0.0;
                longitudActual = 0.0;
                Toast.makeText(this, "Permiso denegado. Usando 0,0", Toast.LENGTH_SHORT).show();
                ejecutarGuardadoEnFirebase();
            }
        }
    }
}