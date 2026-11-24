<script setup>
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import SelectorIdioma from './SelectorIdioma.vue'
import estilos from '../../assets/reserva.module.css'

// En la portada va encima de la foto; en el resto de páginas, sobre fondo azul noche
defineProps({ portada: { type: Boolean, default: false } })

const { t } = useI18n()
const menuAbierto = ref(false)
const cerrarMenu = () => { menuAbierto.value = false }

const secciones = [
  { hash: '#que-hago', texto: 'nav.queHago' },
  { hash: '#sobre-mi', texto: 'nav.sobreMi' },
  { hash: '#tu-fiesta', texto: 'nav.tuFiesta' },
  { hash: '#opiniones', texto: 'nav.opiniones' }
]
</script>

<template>
  <div :class="portada ? undefined : estilos.headerShell">
    <header :class="['nav-wrap', estilos.headerBar]">
      <RouterLink class="brand" :to="{ path: '/', hash: portada ? '#inicio' : '' }" @click="cerrarMenu">
        Festes amb Marta<span>{{ t('marca.lugar') }}</span>
      </RouterLink>
      <button
        class="menu-toggle"
        type="button"
        :aria-label="menuAbierto ? t('nav.cerrarMenu') : t('nav.abrirMenu')"
        :aria-expanded="menuAbierto"
        aria-controls="menu-principal"
        @click="menuAbierto = !menuAbierto"
      ><span /><span /></button>
      <nav id="menu-principal" :class="['nav-links', { 'is-open': menuAbierto }]" :aria-label="t('nav.label')">
        <RouterLink v-for="s in secciones" :key="s.hash" :to="{ path: '/', hash: s.hash }" @click="cerrarMenu">{{ t(s.texto) }}</RouterLink>
        <SelectorIdioma />
        <RouterLink class="nav-cta" to="/presupuesto" @click="cerrarMenu">{{ t('nav.reservar') }} <span aria-hidden="true">↗</span></RouterLink>
      </nav>
    </header>
  </div>
</template>
