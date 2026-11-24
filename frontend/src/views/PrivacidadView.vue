<script setup>
import { watch } from 'vue'
import { useI18n } from 'vue-i18n'
import estilos from '../assets/reserva.module.css'
import CabeceraSitio from '../components/layout/CabeceraSitio.vue'
import PiePagina from '../components/layout/PiePagina.vue'

const { t, tm, rt, locale } = useI18n()
watch(locale, () => { document.title = t('privacidad.tituloPagina') }, { immediate: true })
</script>

<template>
  <CabeceraSitio />
  <main :class="estilos.privacyPage">
    <p class="eyebrow">{{ t('privacidad.antetitulo') }}</p>
    <h1>{{ t('privacidad.titulo') }}</h1>
    <p>{{ t('privacidad.intro') }}</p>
    <template v-for="(seccion, i) in tm('privacidad.secciones')" :key="i">
      <h2>{{ rt(seccion.titulo) }}</h2>
      <p>{{ rt(seccion.texto) }}</p>
    </template>
    <p>{{ t('privacidad.actualizacion') }}</p>
  </main>
  <PiePagina />
</template>
