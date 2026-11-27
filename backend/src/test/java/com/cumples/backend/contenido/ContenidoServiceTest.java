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
}
