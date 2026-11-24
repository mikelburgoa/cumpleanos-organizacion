<script setup>
import { computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import estilos from '../assets/reserva.module.css'
import CabeceraSitio from '../components/layout/CabeceraSitio.vue'
import PiePagina from '../components/layout/PiePagina.vue'
import { DATOS_LEGALES } from '../data/sitio'

// La ruta indica qué bloque de traducciones mostrar: 'privacidad' o 'avisoLegal'
const route = useRoute()
const clave = computed(() => route.meta.textos)
const { t, tm, rt, locale } = useI18n()

watch([locale, clave], () => { document.title = t(`${clave.value}.tituloPagina`) }, { immediate: true })
</script>

<template>
  <CabeceraSitio />
  <main :class="estilos.privacyPage">
    <p class="eyebrow">{{ t(`${clave}.antetitulo`) }}</p>
    <h1>{{ t(`${clave}.titulo`) }}</h1>
    <p>{{ t(`${clave}.intro`) }}</p>
    <template v-for="(seccion, i) in tm(`${clave}.secciones`)" :key="`${clave}-${i}`">
      <h2>{{ rt(seccion.titulo) }}</h2>
      <p>{{ rt(seccion.texto, DATOS_LEGALES) }}</p>
    </template>
    <p>{{ t(`${clave}.actualizacion`) }}</p>
  </main>
  <PiePagina />
</template>
