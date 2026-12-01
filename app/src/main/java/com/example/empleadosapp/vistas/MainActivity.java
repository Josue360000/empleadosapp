package com.example.empleadosapp.vistas;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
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

    private Button btnNuevoEmpleado, btnCerrarSesion, btnErrorTest, btnVerMapa;
    private RecyclerView recyclerView;
    private EmpleadoAdapter adapter;
    private List<Empleado> listaEmpleados;
    private DatabaseReference databaseReference;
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

        btnNuevoEmpleado = findViewById(R.id.btnNuevoEmpleado);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        btnErrorTest = findViewById(R.id.btnErrorTest);
        btnVerMapa = findViewById(R.id.btnVerMapa);
        recyclerView = findViewById(R.id.recyclerView);

        databaseReference = FirebaseDatabase.getInstance().getReference("empleados");
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        listaEmpleados = new ArrayList<>();

        adapter = new EmpleadoAdapter(listaEmpleados, this, empleado -> {
            if (!empleado.getUidCreador().equals(uidActual)) {
                Toast.makeText(this, "No puedes editar un registro ajeno", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(MainActivity.this, FormularioActivity.class);
            intent.putExtra("idEmpleado", empleado.getId());
            startActivity(intent);
        });
        recyclerView.setAdapter(adapter);

        btnNuevoEmpleado.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, FormularioActivity.class);
            startActivity(intent);
        });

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

        btnVerMapa.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, MapaActivity.class);
            startActivity(intent);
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
}