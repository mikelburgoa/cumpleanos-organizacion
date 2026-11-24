<script setup>
import PortadaHero from '../components/home/PortadaHero.vue'
import CintaTematicas from '../components/home/CintaTematicas.vue'
import QueHagoBento from '../components/home/QueHagoBento.vue'
import FiestaAMedida from '../components/home/FiestaAMedida.vue'
import OpinionesFamilias from '../components/home/OpinionesFamilias.vue'
import FiestasRecientes from '../components/home/FiestasRecientes.vue'
import ContactoFecha from '../components/home/ContactoFecha.vue'
import PiePagina from '../components/layout/PiePagina.vue'
</script>

<template>
  <main>
    <PortadaHero />
    <CintaTematicas />
    <QueHagoBento />
    <FiestaAMedida />
    <OpinionesFamilias />
    <FiestasRecientes />
    <ContactoFecha />
  </main>
  <PiePagina />
</template>
