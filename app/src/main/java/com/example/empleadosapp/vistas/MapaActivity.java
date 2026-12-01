package com.example.empleadosapp.vistas;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import com.example.empleadosapp.R;
import com.example.empleadosapp.modelos.Empleado;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class MapaActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private DatabaseReference databaseReference;
    private FusedLocationProviderClient fusedLocationClient;
    private Marker empleadoSeleccionado;
    private Button btnCentrar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mapa);

        btnCentrar = findViewById(R.id.btnCentrarMapa);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        databaseReference = FirebaseDatabase.getInstance().getReference("empleados");

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        btnCentrar.setOnClickListener(v -> centrarEnUbicacionActual());
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                mMap.clear();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    Empleado empleado = dataSnapshot.getValue(Empleado.class);
                    if (empleado != null) {
                        LatLng posicion = new LatLng(empleado.getLatitud(), empleado.getLongitud());
                        Marker marker = mMap.addMarker(new MarkerOptions()
                                .position(posicion)
                                .title(empleado.getNombre() + " " + empleado.getApellido())
                                .snippet(empleado.getPuesto()));
                        if (marker != null) {
                            marker.setTag(empleado);
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MapaActivity.this, "Error al cargar datos", Toast.LENGTH_SHORT).show();
            }
        });

        mMap.setOnMarkerClickListener(marker -> {
            empleadoSeleccionado = marker;
            marker.showInfoWindow();
            return true;
        });

        mMap.setOnInfoWindowClickListener(marker -> {
            Empleado empleado = (Empleado) marker.getTag();
            if (empleado != null) {
                Toast.makeText(MapaActivity.this, "Ficha de: " + empleado.getNombre(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void centrarEnUbicacionActual() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 200);
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null && mMap != null) {
                LatLng actual = new LatLng(location.getLatitude(), location.getLongitude());
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(actual, 15));

                if (empleadoSeleccionado != null) {
                    Empleado empleado = (Empleado) empleadoSeleccionado.getTag();
                    if (empleado != null) {
                        float[] results = new float[1];
                        Location.distanceBetween(location.getLatitude(), location.getLongitude(),
                                empleado.getLatitud(), empleado.getLongitud(), results);
                        Toast.makeText(this, "Distancia al empleado: " + results[0] + " metros", Toast.LENGTH_LONG).show();
                    }
                }
            } else {
                Toast.makeText(this, "No se pudo obtener tu ubicacion", Toast.LENGTH_SHORT).show();
            }
        });
    }
}