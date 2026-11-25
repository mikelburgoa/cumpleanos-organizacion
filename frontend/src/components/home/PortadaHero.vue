<script setup>
import { useEnlaces } from '../../composables/enlaces'
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import CabeceraSitio from '../layout/CabeceraSitio.vue'
import { api } from '../../services/api'

const { t, tm, rt } = useI18n()

// Sábados libres reales, desde el backend. Si falla o no queda ninguno, no se muestra la etiqueta.
const resumen = ref(null)
onMounted(async () => {
  try { resumen.value = await api('/public/disponibilidad/sabados') } catch { resumen.value = null }
})
const textoDisponibles = computed(() => {
  if (!resumen.value || resumen.value.sabadosLibres < 1) return null
  const n = resumen.value.sabadosLibres
  return t('hero.disponibles', { n, enMes: rt(tm('enMeses')[resumen.value.mesIndice]) }, n)
})
const { ancla } = useEnlaces()
</script>

<template>
  <section :id="ancla('inicio')" class="hero">
    <div class="hero-photo" aria-hidden="true" />
    <CabeceraSitio portada />
    <div class="hero-content">
      <p v-if="textoDisponibles" class="availability"><i aria-hidden="true" /> {{ textoDisponibles }}</p>
      <h1>{{ t('hero.tituloInicio') }}<br /> <em>{{ t('hero.tituloDestacado') }}</em> {{ t('hero.tituloFin') }}</h1>
      <p class="hero-copy">{{ t('hero.texto') }}</p>
      <div class="hero-actions">
        <a class="button button-yellow" :href="`#${ancla('contacto')}`">{{ t('hero.consultar') }} <span aria-hidden="true">↗</span></a>
        <a class="button button-outline" :href="`#${ancla('tuFiesta')}`">{{ t('hero.comoFunciona') }} <span aria-hidden="true">↓</span></a>
      </div>
      <div class="hero-caption"><span>01 — 03</span><span>{{ t('hero.pie') }}</span></div>
    </div>
    <div class="hero-side-note" aria-hidden="true">{{ t('hero.lateral') }}</div>
  </section>
</template>
