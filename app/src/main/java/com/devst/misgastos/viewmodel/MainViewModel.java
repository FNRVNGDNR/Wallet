package com.devst.misgastos.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.devst.misgastos.model.Gasto; // Importa tu modelo
import com.devst.misgastos.repositorio.GastoRepositorio; // Importa tu repositorio

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainViewModel extends ViewModel {

    //Attr y estados privados y modificables (solo el ViewModel los cambia)
    private final GastoRepositorio repository = new GastoRepositorio();
    private final MutableLiveData<Gasto> gastoEncontrado = new MutableLiveData<>();
    private final MutableLiveData<List<Gasto>> listaGastos = new MutableLiveData<>();
    private final MutableLiveData<String> toastMessage = new MutableLiveData<>();
    private final MutableLiveData<Long> totalGastado = new MutableLiveData<>();

    // THREAD: hilo en segundo plano para los cálculos, así la interfaz no se bloquea
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // --- Getters para que la Vista "observe" ---

    public LiveData<Gasto> getGastoEncontrado() {
        return gastoEncontrado;
    }

    public LiveData<List<Gasto>> getListaGastos() {
        return listaGastos;
    }

    public LiveData<String> getToastMessage() {
        return toastMessage;
    }

    public LiveData<Long> getTotalGastado() {
        return totalGastado;
    }

    // --- Métodos (Eventos) que vendrán como solicitud de la Vista ---

    public void cargarGastos() {
        repository.listenGastos(listaGastos, toastMessage);
    }

    // CREATE: valida y pide al repositorio crear el gasto
    public void crearGasto(String id, String descripcion, String montoTexto,
                           String categoria, String fecha, String metodoPago,
                           Double latitud, Double longitud) {
        Gasto gasto = validarGasto(id, descripcion, montoTexto, categoria, fecha, metodoPago);
        if (gasto != null) {
            gasto.setLatitud(latitud);
            gasto.setLongitud(longitud);
            repository.crearGasto(id, gasto, toastMessage);
        }
    }

    // UPDATE: valida y pide al repositorio actualizar el gasto
    public void actualizarGasto(String id, String descripcion, String montoTexto,
                                String categoria, String fecha, String metodoPago,
                                Double latitud, Double longitud) {
        Gasto gasto = validarGasto(id, descripcion, montoTexto, categoria, fecha, metodoPago);
        if (gasto != null) {
            gasto.setLatitud(latitud);
            gasto.setLongitud(longitud);
            repository.actualizarGasto(id, gasto, toastMessage);
        }
    }

    // Valida los datos del formulario. Devuelve el Gasto si son válidos o null si hay un error
    private Gasto validarGasto(String id, String descripcion, String montoTexto,
                               String categoria, String fecha, String metodoPago) {
        //Consultas de negocio (validaciones)
        if (id.isEmpty() || descripcion.isEmpty() || montoTexto.isEmpty() || fecha.isEmpty()) {
            toastMessage.setValue("Error: ID, Descripción, Monto y Fecha no pueden estar vacíos");
            return null;
        }

        //TRY-CATCH: el monto debe ser un número
        long monto;
        try {
            monto = Long.parseLong(montoTexto);
        } catch (NumberFormatException e) {
            toastMessage.setValue("Error: El monto debe ser un número");
            return null;
        }

        if (monto <= 0) {
            toastMessage.setValue("Error: El monto debe ser mayor a 0");
            return null;
        }
        if (!esFechaValida(fecha)) {
            toastMessage.setValue("Error: La fecha debe tener el formato dd/mm/aaaa");
            return null;
        }
        return new Gasto(id, descripcion, monto, categoria, fecha, metodoPago);
    }

    public void buscarGasto(String id) {
        if (id.isEmpty()) {
            toastMessage.setValue("Error: Ingrese un ID para buscar");
            return;
        }
        repository.getGasto(id, gastoEncontrado, toastMessage);
    }

    public void eliminarGasto(String id) {
        if (id.isEmpty()) {
            toastMessage.setValue("Error: Ingrese un ID para eliminar");
            return;
        }
        // El repositorio limpia el formulario solo si el gasto realmente se eliminó
        repository.deleteGasto(id, gastoEncontrado, toastMessage);
    }

    // Selecciona un gasto de la lista para mostrarlo en el formulario
    public void seleccionarGasto(Gasto gasto) {
        gastoEncontrado.setValue(gasto);
    }

    // THREAD: suma los montos en segundo plano y entrega el resultado con postValue()
    // (postValue se usa desde un hilo que no es el principal; setValue solo desde la UI)
    public void calcularTotalEnSegundoPlano(List<Gasto> gastos) {
        List<Gasto> copia = new java.util.ArrayList<>(gastos);
        executor.execute(() -> {
            long total = 0;
            for (Gasto gasto : copia) {
                total += gasto.getMonto();
            }
            totalGastado.postValue(total);
        });
    }

    // Comprueba que la fecha exista y tenga el formato dd/MM/yyyy
    private boolean esFechaValida(String fecha) {
        SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        formato.setLenient(false);

        //TRY-CATCH
        try {
            formato.parse(fecha);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    // Al cerrar sesión dejamos de escuchar los gastos del usuario
    public void detenerGastos() {
        repository.stopListening();
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        repository.stopListening();
        executor.shutdown(); // Libera el hilo al cerrar la pantalla
    }
}
