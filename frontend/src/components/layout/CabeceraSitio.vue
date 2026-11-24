<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useI18n } from 'vue-i18n'
import SelectorIdioma from './SelectorIdioma.vue'

// En la portada va transparente encima de la foto y se vuelve azul noche al bajar;
// en el resto de páginas es azul noche siempre. En los dos casos se queda fija arriba.
const props = defineProps({ portada: { type: Boolean, default: false } })

const { t } = useI18n()
const menuAbierto = ref(false)
const cerrarMenu = () => { menuAbierto.value = false }

const desplazado = ref(false)
const alDesplazar = () => { desplazado.value = window.scrollY > 30 }
onMounted(() => { alDesplazar(); window.addEventListener('scroll', alDesplazar, { passive: true }) })
onUnmounted(() => window.removeEventListener('scroll', alDesplazar))

const solida = computed(() => !props.portada || desplazado.value || menuAbierto.value)

const secciones = [
  { hash: '#que-hago', texto: 'nav.queHago' },
  { hash: '#sobre-mi', texto: 'nav.sobreMi' },
  { hash: '#tu-fiesta', texto: 'nav.tuFiesta' },
  { hash: '#opiniones', texto: 'nav.opiniones' }
]
</script>

<template>
  <div :class="['cabecera-hueco', { 'cabecera-hueco--pagina': !portada }]">
    <div :class="['cabecera-fija', { 'cabecera-solida': solida, 'cabecera-encogida': desplazado }]">
    <header class="nav-wrap">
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
  </div>
</template>
