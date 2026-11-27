<script setup>
import { watch } from 'vue'
import { useI18n } from 'vue-i18n'
import PortadaHero from '../components/home/PortadaHero.vue'
import CintaTematicas from '../components/home/CintaTematicas.vue'
import QueHagoBento from '../components/home/QueHagoBento.vue'
import FiestaAMedida from '../components/home/FiestaAMedida.vue'
import OpinionesFamilias from '../components/home/OpinionesFamilias.vue'
import FiestasRecientes from '../components/home/FiestasRecientes.vue'
import PreguntasFrecuentes from '../components/home/PreguntasFrecuentes.vue'
import ContactoFecha from '../components/home/ContactoFecha.vue'
import PiePagina from '../components/layout/PiePagina.vue'

const { t, locale } = useI18n()
watch(locale, () => { document.title = t('portada.tituloPagina') }, { immediate: true })
</script>

<template>
  <main>
    <PortadaHero />
    <CintaTematicas />
    <QueHagoBento />
    <FiestaAMedida />
    <OpinionesFamilias />
    <FiestasRecientes />
    <PreguntasFrecuentes />
    <ContactoFecha />
  </main>
  <PiePagina />
</template>
