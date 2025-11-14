package com.example.proyectoapli

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

class ReportsFragment : Fragment(), OnMapReadyCallback {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ReportAdapter
    private lateinit var mapView: MapView
    private lateinit var spinnerFiltro: Spinner
    private lateinit var searchInput: EditText
    private lateinit var tvCountReports: TextView
    private lateinit var btnShowAll: View
    private var googleMap: GoogleMap? = null

    private val db = FirebaseFirestore.getInstance()
    private val MAPVIEW_BUNDLE_KEY = "MapViewBundleKey"
    private val todosReportes = mutableListOf<ReportItem>()
    private val reportMarkerMap = HashMap<ReportItem, Marker>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_reports, container, false)

        recyclerView = view.findViewById(R.id.reports_recycler_view)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = ReportAdapter { reporte -> moverCamaraAReporte(reporte) }
        recyclerView.adapter = adapter

        spinnerFiltro = view.findViewById(R.id.spinnerFiltro)
        searchInput = view.findViewById(R.id.search_input)
        tvCountReports = view.findViewById(R.id.tv_count_reports)
        btnShowAll = view.findViewById(R.id.btn_show_all)

        configurarSpinner()
        configurarBusqueda()
        configurarBotonMostrarTodo()

        mapView = view.findViewById(R.id.mapView)
        val mapViewBundle = savedInstanceState?.getBundle(MAPVIEW_BUNDLE_KEY)
        mapView.onCreate(mapViewBundle)
        mapView.getMapAsync(this)

        cargarReportes()

        return view
    }

    private fun configurarSpinner() {
        val opcionesFiltro = listOf(
            "Todos", "Urgentes", "No urgentes",
            "Emergencia Médica", "Violencia Doméstica", "Accidente de Tránsito", "Incendio"
        )

        val spinnerAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            opcionesFiltro
        )
        spinnerFiltro.adapter = spinnerAdapter

        spinnerFiltro.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                aplicarFiltro(spinnerFiltro.selectedItem.toString(), searchInput.text.toString())
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun configurarBusqueda() {
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {}
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                aplicarFiltro(spinnerFiltro.selectedItem.toString(), s.toString())
            }
        })
    }

    private fun configurarBotonMostrarTodo() {
        btnShowAll.setOnClickListener {
            if (todosReportes.isNotEmpty()) {
                val builder = LatLngBounds.Builder()
                todosReportes.forEach {
                    builder.include(LatLng(it.latitud, it.longitud))
                }
                val bounds = builder.build()
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 150))
            }
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(-8.1091, -79.0215), 13f))
        googleMap?.uiSettings?.isZoomControlsEnabled = true
        googleMap?.uiSettings?.isMapToolbarEnabled = false
    }

    private fun cargarReportes() {
        db.collection("reportes_detallados")
            .orderBy("fecha_hora", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.e("ReportsFragment", "❌ Error al escuchar reportes", e)
                    return@addSnapshotListener
                }

                todosReportes.clear()
                googleMap?.clear()
                reportMarkerMap.clear()

                for (document in snapshots!!) {
                    try {
                        val tipo = document.getString("tipo_incidente") ?: "Sin tipo"
                        val detalles = document.getString("detalles") ?: "Sin detalles"
                        val direccion = document.getString("direccion") ?: "Ubicación desconocida"
                        val nivel = document.getString("nivel")?.uppercase(Locale.getDefault()) ?: "NO_URGENTE"
                        val fecha = when (val rawFecha = document.get("fecha_hora")) {
                            is com.google.firebase.Timestamp -> {
                                val date = rawFecha.toDate()
                                val formato = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale("es", "PE"))
                                formato.format(date)
                            }
                            else -> "Sin fecha"
                        }
                        val lat = document.getDouble("latitud") ?: 0.0
                        val lng = document.getDouble("longitud") ?: 0.0
                        if (lat != 0.0 && lng != 0.0)
                            todosReportes.add(ReportItem(tipo, detalles, direccion, fecha, nivel, lat, lng))
                    } catch (ex: Exception) {
                        Log.e("ReportsFragment", "⚠️ Error procesando documento: ${ex.message}")
                    }
                }
                aplicarFiltro(spinnerFiltro.selectedItem?.toString() ?: "Todos", searchInput.text.toString())
            }
    }

    private fun aplicarFiltro(filtro: String, textoBusqueda: String) {
        googleMap?.clear()
        reportMarkerMap.clear()

        var listaFiltrada = when (filtro) {
            "Urgentes" -> todosReportes.filter { it.urgencia == "URGENTE" }
            "No urgentes" -> todosReportes.filter { it.urgencia == "NO_URGENTE" }
            "Emergencia Médica" -> todosReportes.filter { it.tipo.contains("médica", true) }
            "Violencia Doméstica" -> todosReportes.filter { it.tipo.contains("violencia", true) }
            "Accidente de Tránsito" -> todosReportes.filter { it.tipo.contains("tránsito", true) }
            "Incendio" -> todosReportes.filter { it.tipo.contains("incendio", true) }
            else -> todosReportes
        }

        if (textoBusqueda.isNotEmpty()) {
            listaFiltrada = listaFiltrada.filter {
                it.tipo.contains(textoBusqueda, true) || it.detalles.contains(textoBusqueda, true)
            }
        }

        tvCountReports.text = "Mostrando ${listaFiltrada.size} reportes"

        for (reporte in listaFiltrada) {
            val color = when (reporte.urgencia) {
                "URGENTE" -> BitmapDescriptorFactory.HUE_RED
                "NO_URGENTE" -> BitmapDescriptorFactory.HUE_GREEN
                else -> BitmapDescriptorFactory.HUE_AZURE
            }
            val marker = googleMap?.addMarker(
                MarkerOptions()
                    .position(LatLng(reporte.latitud, reporte.longitud))
                    .title("${reporte.tipo} (${reporte.urgencia})")
                    .snippet("Detalles: ${reporte.detalles}\nDirección: ${reporte.direccion}")
                    .icon(BitmapDescriptorFactory.defaultMarker(color))
            )
            if (marker != null) reportMarkerMap[reporte] = marker
        }

        adapter.submitList(listaFiltrada)
    }

    private fun moverCamaraAReporte(reporte: ReportItem) {
        val marker = reportMarkerMap[reporte]
        if (marker != null) {
            googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(marker.position, 16f))
            marker.showInfoWindow()
        }
    }

    // Ciclo de vida del MapView
    override fun onResume() { super.onResume(); mapView.onResume() }
    override fun onStart() { super.onStart(); mapView.onStart() }
    override fun onStop() { super.onStop(); mapView.onStop() }
    override fun onPause() { mapView.onPause(); super.onPause() }
    override fun onDestroy() { mapView.onDestroy(); super.onDestroy() }
    override fun onLowMemory() { super.onLowMemory(); mapView.onLowMemory() }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val mapViewBundle = outState.getBundle(MAPVIEW_BUNDLE_KEY) ?: Bundle()
        outState.putBundle(MAPVIEW_BUNDLE_KEY, mapViewBundle)
        mapView.onSaveInstanceState(mapViewBundle)
    }
}
