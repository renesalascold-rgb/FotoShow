package com.rene.fotoshow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LogicaTest {

    @Test
    fun fotoHorizontalEnPantallaVertical_quedaCentradaArribaYAbajo() {
        val m = marcoAjustado(1080f, 2400f, 4f / 3f)
        assertEquals(0f, m.x, 0.01f)
        assertEquals(1080f, m.ancho, 0.01f)
        assertEquals(810f, m.alto, 0.01f)
        assertEquals((2400f - 810f) / 2f, m.y, 0.01f)
    }

    @Test
    fun fotoVerticalEnPantallaHorizontal_quedaCentradaALosLados() {
        val m = marcoAjustado(2400f, 1080f, 3f / 4f)
        assertEquals(0f, m.y, 0.01f)
        assertEquals(1080f, m.alto, 0.01f)
        assertEquals(810f, m.ancho, 0.01f)
        assertEquals((2400f - 810f) / 2f, m.x, 0.01f)
    }

    @Test
    fun sinAspecto_usaTodoElContenedor() {
        val m = marcoAjustado(500f, 300f, 0f)
        assertEquals(Marco(0f, 0f, 500f, 300f), m)
    }

    @Test
    fun qrDeInstagram_aceptaVariasFormas() {
        val esperado = "https://instagram.com/rene.iso"
        assertEquals(esperado, contenidoQr(TipoQr.INSTAGRAM, "rene.iso"))
        assertEquals(esperado, contenidoQr(TipoQr.INSTAGRAM, "@rene.iso"))
        assertEquals(esperado, contenidoQr(TipoQr.INSTAGRAM, " https://www.instagram.com/rene.iso/?igsh=abc "))
        assertNull(contenidoQr(TipoQr.INSTAGRAM, "   "))
        assertNull(contenidoQr(TipoQr.INSTAGRAM, "@"))
    }

    @Test
    fun qrDeWhatsApp_agregaLada52() {
        assertEquals("https://wa.me/525512345678", contenidoQr(TipoQr.WHATSAPP, "55 1234 5678"))
        assertEquals("https://wa.me/525512345678", contenidoQr(TipoQr.WHATSAPP, "+52 55 1234 5678"))
        assertNull(contenidoQr(TipoQr.WHATSAPP, "1234"))
    }

    @Test
    fun qrDeEnlace_agregaHttps() {
        assertEquals("https://ejemplo.com", contenidoQr(TipoQr.ENLACE, "ejemplo.com"))
        assertEquals("http://ejemplo.com", contenidoQr(TipoQr.ENLACE, "http://ejemplo.com"))
    }

    @Test
    fun ordenAlAzar_tieneTodasLasFotosUnaVez() {
        val orden = crearOrden(30, true, Random(7))
        assertEquals((0 until 30).toList(), orden.sorted())
        assertEquals((0 until 5).toList(), crearOrden(5, false))
    }

    @Test
    fun frasesRotativas_cambianDeEstiloYDeLugar() {
        val a = globoParaFrase("¡Acércate!", 0)
        val b = globoParaFrase("¡Acércate!", 1)
        assertTrue(a.estilo != b.estilo || a.x != b.x || a.y != b.y)
        assertEquals(a, globoParaFrase("¡Acércate!", 0))
        // Funciona con números negativos y muy grandes.
        globoParaFrase("x", -3)
        globoParaFrase("x", Int.MAX_VALUE)
    }

    @Test
    fun transicionFija_siempreLaMisma() {
        repeat(20) { assertEquals(TipoTransicion.ZOOM, elegirTransicion(Transicion.ZOOM)) }
    }
}
