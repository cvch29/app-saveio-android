package com.savefinancial.saveio.carga

import org.junit.Assert.assertTrue
import org.junit.Test

class CargaDependenciasTest {

    private val clases = listOf(
        "retrofit2.Retrofit",
        "okhttp3.OkHttpClient",
        "com.google.gson.Gson",
        "com.squareup.moshi.Moshi",
        "com.fasterxml.jackson.databind.ObjectMapper",
        "org.apache.commons.lang3.StringUtils",
        "org.apache.poi.ss.usermodel.Workbook",
        "org.jsoup.Jsoup",
        "io.reactivex.rxjava3.core.Observable",
        "kotlinx.datetime.Instant",
        "arrow.core.Either",
        "com.google.common.collect.ImmutableList",
        "com.google.zxing.MultiFormatWriter",
        "com.github.benmanes.caffeine.cache.Caffeine",
        "org.joda.time.DateTime",
    )

    @Test
    fun `las librerias de terceros estan en el classpath`() {
        val faltantes = clases.filter { runCatching { Class.forName(it, false, javaClass.classLoader) }.isFailure }
        assertTrue("Faltan: $faltantes", faltantes.isEmpty())
    }
}
