package com.devst.misgastos.ui;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.devst.misgastos.R;
import com.devst.misgastos.model.Gasto;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.text.NumberFormat;
import java.util.Locale;

// DETALLE DEL GASTO: muestra los datos recibidos por putExtra, la ubicación en un mapa
// y ofrece 5 Intents implícitos (cámara, Maps, compartir, web y correo)
public class DetalleGastoActivity extends AppCompatActivity {

    // Claves de los datos que se transfieren entre Activities
    public static final String EXTRA_ID = "extra_id";
    public static final String EXTRA_DESCRIPCION = "extra_descripcion";
    public static final String EXTRA_MONTO = "extra_monto";
    public static final String EXTRA_CATEGORIA = "extra_categoria";
    public static final String EXTRA_FECHA = "extra_fecha";
    public static final String EXTRA_METODO_PAGO = "extra_metodo_pago";
    public static final String EXTRA_LATITUD = "extra_latitud";
    public static final String EXTRA_LONGITUD = "extra_longitud";

    // Correo de soporte de prueba (dominio reservado, no es una cuenta real)
    private static final String CORREO_SOPORTE = "soporte.mywallet@example.com";

    // INTENT EXPLÍCITO: arma el Intent con todos los datos del gasto (putExtra)
    public static Intent crearIntent(Context context, Gasto gasto) {
        Intent intent = new Intent(context, DetalleGastoActivity.class);
        intent.putExtra(EXTRA_ID, gasto.getId());
        intent.putExtra(EXTRA_DESCRIPCION, gasto.getDescripcion());
        intent.putExtra(EXTRA_MONTO, gasto.getMonto());
        intent.putExtra(EXTRA_CATEGORIA, gasto.getCategoria());
        intent.putExtra(EXTRA_FECHA, gasto.getFecha());
        intent.putExtra(EXTRA_METODO_PAGO, gasto.getMetodoPago());
        if (gasto.tieneUbicacion()) {
            intent.putExtra(EXTRA_LATITUD, gasto.getLatitud());
            intent.putExtra(EXTRA_LONGITUD, gasto.getLongitud());
        }
        return intent;
    }

    //Attr
    private String id, descripcion, categoria, fecha, metodoPago;
    private long monto;
    private Double latitud, longitud;
    private MapView mapa;
    private ImageView ivBoleta;
    private final NumberFormat formatoPesos = NumberFormat.getIntegerInstance(new Locale("es", "CL"));

    // INTENT IMPLÍCITO 1 (cámara) con resultado: recibe la miniatura de la foto
    private final ActivityResultLauncher<Intent> camaraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() == RESULT_OK && resultado.getData() != null
                        && resultado.getData().getExtras() != null) {
                    @SuppressWarnings("deprecation")
                    Bitmap foto = (Bitmap) resultado.getData().getExtras().get("data");
                    if (foto != null) {
                        ivBoleta.setImageBitmap(foto);
                        ivBoleta.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        Toast.makeText(this, R.string.foto_lista, Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // osmdroid exige identificar la app antes de descargar el mapa
        Configuration.getInstance().setUserAgentValue(getPackageName());
        setContentView(R.layout.activity_detalle_gasto);

        leerDatosRecibidos();
        mostrarDatos();
        configurarMapa();
        configurarBotones();
    }

    // Recibe los datos enviados por MainActivity
    private void leerDatosRecibidos() {
        Intent intent = getIntent();
        id = intent.getStringExtra(EXTRA_ID);
        descripcion = intent.getStringExtra(EXTRA_DESCRIPCION);
        monto = intent.getLongExtra(EXTRA_MONTO, 0);
        categoria = intent.getStringExtra(EXTRA_CATEGORIA);
        fecha = intent.getStringExtra(EXTRA_FECHA);
        metodoPago = intent.getStringExtra(EXTRA_METODO_PAGO);
        if (intent.hasExtra(EXTRA_LATITUD) && intent.hasExtra(EXTRA_LONGITUD)) {
            latitud = intent.getDoubleExtra(EXTRA_LATITUD, 0);
            longitud = intent.getDoubleExtra(EXTRA_LONGITUD, 0);
        }
    }

    private void mostrarDatos() {
        ((TextView) findViewById(R.id.tvDetalleDescripcion)).setText(descripcion);
        ((TextView) findViewById(R.id.tvDetalleMonto)).setText("$" + formatoPesos.format(monto));
        ((TextView) findViewById(R.id.tvDetalleInfo)).setText(
                getString(R.string.detalle_info, categoria, metodoPago, fecha, id));
        ivBoleta = findViewById(R.id.ivBoleta);
    }

    // GPS Y MAPA: muestra un marcador en la ubicación donde se registró el gasto
    @SuppressLint("ClickableViewAccessibility")
    private void configurarMapa() {
        mapa = findViewById(R.id.mapa);
        TextView tvCoordenadas = findViewById(R.id.tvCoordenadas);

        if (latitud == null || longitud == null) {
            mapa.setVisibility(View.GONE);
            tvCoordenadas.setText(R.string.sin_ubicacion);
            findViewById(R.id.btnVerEnMaps).setEnabled(false);
            return;
        }

        tvCoordenadas.setText(String.format(Locale.US, "Lat: %.6f   Lng: %.6f", latitud, longitud));
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);

        GeoPoint punto = new GeoPoint(latitud, longitud);
        mapa.getController().setZoom(17.0);
        mapa.getController().setCenter(punto);

        Marker marcador = new Marker(mapa);
        marcador.setPosition(punto);
        marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marcador.setTitle(descripcion);
        mapa.getOverlays().add(marcador);

        // Permite mover el mapa sin que se desplace el ScrollView
        mapa.setOnTouchListener((v, evento) -> {
            v.getParent().requestDisallowInterceptTouchEvent(true);
            return false;
        });
    }

    private void configurarBotones() {
        // INTENT IMPLÍCITO 1: cámara para fotografiar la boleta
        findViewById(R.id.btnFotoBoleta).setOnClickListener(v -> {
            try {
                camaraLauncher.launch(new Intent(MediaStore.ACTION_IMAGE_CAPTURE));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, R.string.sin_app, Toast.LENGTH_SHORT).show();
            }
        });

        // INTENT IMPLÍCITO 2: abrir la ubicación en Google Maps (esquema geo:)
        findViewById(R.id.btnVerEnMaps).setOnClickListener(v -> {
            Uri geo = Uri.parse("geo:" + latitud + "," + longitud
                    + "?q=" + latitud + "," + longitud + "(" + Uri.encode(descripcion) + ")");
            abrirIntentImplicito(new Intent(Intent.ACTION_VIEW, geo));
        });

        // INTENT IMPLÍCITO 3: compartir el gasto (WhatsApp, correo, etc.)
        findViewById(R.id.btnCompartir).setOnClickListener(v -> {
            Intent compartir = new Intent(Intent.ACTION_SEND);
            compartir.setType("text/plain");
            compartir.putExtra(Intent.EXTRA_TEXT, armarResumen());
            abrirIntentImplicito(Intent.createChooser(compartir, getString(R.string.compartir_con)));
        });

        // INTENT IMPLÍCITO 4: buscar el comercio o producto en la web
        findViewById(R.id.btnBuscarWeb).setOnClickListener(v -> {
            Uri busqueda = Uri.parse("https://www.google.com/search?q=" + Uri.encode(descripcion));
            abrirIntentImplicito(new Intent(Intent.ACTION_VIEW, busqueda));
        });

        // INTENT IMPLÍCITO 5: enviar un correo a soporte sobre este gasto
        findViewById(R.id.btnSoporte).setOnClickListener(v -> {
            Intent correo = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"));
            correo.putExtra(Intent.EXTRA_EMAIL, new String[]{CORREO_SOPORTE});
            correo.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.asunto_soporte, id));
            correo.putExtra(Intent.EXTRA_TEXT, armarResumen());
            abrirIntentImplicito(correo);
        });

        // Volver a MainActivity con el ID para editarlo en el formulario
        findViewById(R.id.btnEditar).setOnClickListener(v -> {
            Intent resultado = new Intent();
            resultado.putExtra(EXTRA_ID, id);
            setResult(RESULT_OK, resultado);
            finish();
        });

        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());
    }

    // Abre un Intent implícito y avisa si no hay ninguna app que pueda atenderlo
    private void abrirIntentImplicito(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.sin_app, Toast.LENGTH_SHORT).show();
        }
    }

    // Texto que se comparte o se envía por correo
    private String armarResumen() {
        StringBuilder texto = new StringBuilder();
        texto.append("Gasto registrado en MyWallet\n")
                .append(descripcion).append(": $").append(formatoPesos.format(monto)).append("\n")
                .append(categoria).append(" · ").append(metodoPago).append(" · ").append(fecha);
        if (latitud != null && longitud != null) {
            texto.append("\nUbicación: https://www.openstreetmap.org/?mlat=").append(latitud)
                    .append("&mlon=").append(longitud).append("#map=17/")
                    .append(latitud).append("/").append(longitud);
        }
        return texto.toString();
    }

    // CICLO DE VIDA: el mapa se pausa y reanuda junto con la Activity
    @Override
    protected void onResume() {
        super.onResume();
        if (mapa != null) mapa.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapa != null) mapa.onPause();
    }
}
