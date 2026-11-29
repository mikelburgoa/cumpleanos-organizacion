package com.cumples.backend.contenido;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.cumples.backend.comun.PeticionInvalidaException;

class ContenidoServiceTest {

    private TarifaRepository tarifas;
    private TarifaExtraRepository extras;
    private ContenidoService servicio;
    private Tarifa tarifa;

    @BeforeEach
    void preparar() throws Exception {
        tarifas = mock(TarifaRepository.class);
        extras = mock(TarifaExtraRepository.class);
        var constructor = Tarifa.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        tarifa = constructor.newInstance();
        when(tarifas.findById((short) 1)).thenReturn(Optional.of(tarifa));
        when(extras.findAllByOrderByOrden()).thenReturn(List.of());
        servicio = new ContenidoService(tarifas, extras, mock(PreguntaFrecuenteRepository.class), Clock.systemUTC());
    }

    @Test
    void sinPublicarLaWebNoVeNingunPrecio() {
        ReflectionTestUtils.setField(tarifa, "precioTarde", 200);
        assertThat(servicio.preciosPublicos().publicados()).isFalse();
        assertThat(servicio.preciosPublicos().tarde()).isNull();
    }

    @Test
    void noSePuedePublicarSinNingunPrecio() {
        var vacio = new ContenidoService.Precios(true, null, null, null, List.of());
        assertThatThrownBy(() -> servicio.guardarPrecios(vacio))
                .isInstanceOf(PeticionInvalidaException.class).hasMessage("precios_vacios");
        verify(extras, never()).borrarTodos();
    }

    @Test
    void sePuedePublicarSoloConServiciosSinPrecioBase() {
        servicio.guardarPrecios(new ContenidoService.Precios(true, null, null, null,
                List.of(new ContenidoService.Extra("Pintacaras", "Pintacares", 40, false))));
        assertThat(servicio.preciosPublicos().publicados()).isTrue();
    }

    @Test
    void alPublicarLaWebVeLosPrecios() {
        servicio.guardarPrecios(new ContenidoService.Precios(true, null, 180, null,
                List.of(new ContenidoService.Extra(" Piñata ", "Pinyata", 25, false), new ContenidoService.Extra("Merienda", "Berenar", 4, true))));
        assertThat(servicio.preciosPublicos().publicados()).isTrue();
        assertThat(servicio.preciosPublicos().tarde()).isEqualTo(180);
    }

    private void conTarifas() {
        ReflectionTestUtils.setField(tarifa, "publicada", true);
        ReflectionTestUtils.setField(tarifa, "precioTarde", 50);
        when(extras.findAllByOrderByOrden()).thenReturn(List.of(
                new TarifaExtra(0, "Merienda", "Berenar", 4, true),
                new TarifaExtra(1, "Piñata", "Pinyata", 25, false)));
    }

    @Test
    void elServidorCalculaElPrecioConSusTarifas() {
        conTarifas();
        var e = servicio.estimar(com.cumples.backend.solicitud.Franja.TARDE, 10, List.of("Berenar", "piñata"));
        assertThat(e.servicios()).isEqualTo("Merienda, Piñata"); // reconoce el nombre en catalán y sin mayúsculas
        assertThat(e.precio()).isEqualTo(50 + 4 * 10 + 25);
    }

    @Test
    void ignoraServiciosInventados() {
        conTarifas();
        var e = servicio.estimar(com.cumples.backend.solicitud.Franja.TARDE, 10, List.of("Castillo hinchable gratis"));
        assertThat(e.servicios()).isNull();
        assertThat(e.precio()).isEqualTo(50);
    }

    @Test
    void sinNinosNoCalculaLoQueVaPorNino() {
        conTarifas();
        assertThat(servicio.estimar(com.cumples.backend.solicitud.Franja.TARDE, null, List.of("Merienda")).precio()).isNull();
    }

    @Test
    void sinPreciosPublicadosNoHayPrecioPeroSeGuardaLoElegido() {
        when(extras.findAllByOrderByOrden()).thenReturn(List.of(new TarifaExtra(0, "Piñata", "Pinyata", 25, false)));
        var e = servicio.estimar(com.cumples.backend.solicitud.Franja.MANANA, 8, List.of("Piñata"));
        assertThat(e.precio()).isNull();
        assertThat(e.servicios()).isEqualTo("Piñata");
        assertThat(e.ninos()).isEqualTo(8);
    }
}
