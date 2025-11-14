package com.example.proyectoapli // Se mantiene el paquete original

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.proyectoapli.ReportsFragment // Usando tu fragmento original
import com.example.proyectoapli.ChatFragment
import com.example.proyectoapli.ConfigFragment

/**
 * Adaptador que gestiona los fragmentos para el ViewPager2 de la navegación principal.
 */
class SectionsPagerAdapter(fragmentManager: FragmentManager, lifecycle: Lifecycle) :
    FragmentStateAdapter(fragmentManager, lifecycle) {

    // MEJORA 1: Evitar "números mágicos"
    // Usamos constantes para que el código sea más legible y fácil de mantener.
    private object TabPosition {
        const val HOME = 0
        const val REPORT = 1 // Placeholder, como en tu código original
        const val CHAT = 2
        const val CONFIG = 3
    }

    // MEJORA 2: Devolver un número fijo de pestañas
    // Es más seguro y claro que contar los elementos de un array.
    override fun getItemCount(): Int {
        return 4 // Total de 4 pestañas
    }

    /**
     * Crea y retorna el fragmento apropiado para la posición dada.
     */
    override fun createFragment(position: Int): Fragment {
        return when (position) {
            TabPosition.HOME -> ReportsFragment()
            TabPosition.REPORT -> ReportsFragment() // Se mantiene tu lógica original
            TabPosition.CHAT -> ChatFragment()
            TabPosition.CONFIG -> ConfigFragment()
            // MEJORA 3: Manejo de errores
            // Esto previene un crash inesperado si por alguna razón se solicita una posición no válida.
            else -> throw IllegalStateException("Posición de Fragmento no válida: $position")
        }
    }
}
