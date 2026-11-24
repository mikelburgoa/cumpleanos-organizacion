<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import SelectorIdioma from '../layout/SelectorIdioma.vue'
import { enlaceWhatsapp } from '../../data/sitio'
import { api } from '../../services/api'

const { t, tm, rt } = useI18n()
const menuAbierto = ref(false)
const cerrarMenu = () => { menuAbierto.value = false }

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
const whatsapp = computed(() => enlaceWhatsapp(t('contacto.whatsappMensaje')))
</script>

<template>
  <section id="inicio" class="hero">
    <div class="hero-photo" aria-hidden="true" />
    <header class="nav-wrap">
      <a class="brand" href="#inicio">Festes amb Marta<span>{{ t('marca.lugar') }}</span></a>
      <button
        class="menu-toggle"
        type="button"
        :aria-label="menuAbierto ? t('nav.cerrarMenu') : t('nav.abrirMenu')"
        :aria-expanded="menuAbierto"
        aria-controls="menu-principal"
        @click="menuAbierto = !menuAbierto"
      ><span /><span /></button>
      <nav id="menu-principal" :class="['nav-links', { 'is-open': menuAbierto }]" :aria-label="t('nav.label')">
        <a href="#que-hago" @click="cerrarMenu">{{ t('nav.queHago') }}</a>
        <a href="#sobre-mi" @click="cerrarMenu">{{ t('nav.sobreMi') }}</a>
        <a href="#tu-fiesta" @click="cerrarMenu">{{ t('nav.tuFiesta') }}</a>
        <a href="#opiniones" @click="cerrarMenu">{{ t('nav.opiniones') }}</a>
        <SelectorIdioma />
        <a class="nav-cta" :href="whatsapp" target="_blank" rel="noopener noreferrer">{{ t('nav.reservar') }} <span aria-hidden="true">↗</span></a>
      </nav>
    </header>
    <div class="hero-content">
      <p v-if="textoDisponibles" class="availability"><i aria-hidden="true" /> {{ textoDisponibles }}</p>
      <h1>{{ t('hero.tituloInicio') }}<br /> <em>{{ t('hero.tituloDestacado') }}</em> {{ t('hero.tituloFin') }}</h1>
      <p class="hero-copy">{{ t('hero.texto') }}</p>
      <div class="hero-actions">
        <a class="button button-yellow" href="#contacto">{{ t('hero.consultar') }} <span aria-hidden="true">↗</span></a>
        <a class="button button-outline" href="#tu-fiesta">{{ t('hero.comoFunciona') }} <span aria-hidden="true">↓</span></a>
      </div>
      <div class="hero-caption"><span>01 — 03</span><span>{{ t('hero.pie') }}</span></div>
    </div>
    <div class="hero-side-note" aria-hidden="true">{{ t('hero.lateral') }}</div>
  </section>
</template>
