package com.savefinancial.saveio

import android.content.Context
import com.savefinancial.saveio.core.analytics.Rastreador
import com.savefinancial.saveio.core.analytics.RastreadorConConsentimiento
import com.savefinancial.saveio.core.analytics.RastreadorRegistro
import com.savefinancial.saveio.core.common.AlmacenClaveValor
import com.savefinancial.saveio.core.common.RelojSistema
import com.savefinancial.saveio.core.featureflags.Banderas
import com.savefinancial.saveio.core.featureflags.Plan
import com.savefinancial.saveio.core.storage.AlmacenPreferencias
import com.savefinancial.saveio.data.currentUserPlan
import com.savefinancial.saveio.feature.ajustes.RepositorioPreferencias
import com.savefinancial.saveio.feature.seguridad.GestorBloqueo
import com.savefinancial.saveio.feature.sincronizacion.ColaPendientes
import com.savefinancial.saveio.feature.sincronizacion.ui.almacenSincronizacion
import com.savefinancial.saveio.feature.sincronizacion.ui.colaPendientes
import com.savefinancial.saveio.feature.vencimientos.RepositorioVencimientos
import com.savefinancial.saveio.feature.vencimientos.ui.repositorioVencimientos

class Servicios(context: Context) {
    val ajustes: AlmacenClaveValor = AlmacenPreferencias(context, "saveio_ajustes")
    val preferencias = RepositorioPreferencias(ajustes)
    val plan: () -> Plan = { Plan.desde(currentUserPlan()) }
    val banderas = Banderas(plan, ajustes)
    val bloqueo = GestorBloqueo(AlmacenPreferencias(context, "saveio_seguridad"), RelojSistema)
    val cola: ColaPendientes = colaPendientes(almacenSincronizacion(context))
    val vencimientos: RepositorioVencimientos = repositorioVencimientos(context)
    val analitica: Rastreador = RastreadorConConsentimiento(ajustes, RastreadorRegistro).apply {
        if (BuildConfig.DEBUG) consentimiento = true
    }
}

val Context.servicios: Servicios get() = (applicationContext as SaveIOApp).servicios
