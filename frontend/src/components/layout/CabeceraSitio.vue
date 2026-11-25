<script setup>
import { useEnlaces } from '../../composables/enlaces'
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
  { ancla: 'queHago', texto: 'nav.queHago' },
  { ancla: 'sobreMi', texto: 'nav.sobreMi' },
  { ancla: 'tuFiesta', texto: 'nav.tuFiesta' },
  { ancla: 'opiniones', texto: 'nav.opiniones' }
]
const { enlace } = useEnlaces()
</script>

<template>
  <div :class="['cabecera-hueco', { 'cabecera-hueco--pagina': !portada }]">
    <div :class="['cabecera-fija', { 'cabecera-solida': solida, 'cabecera-encogida': desplazado }]">
    <header class="nav-wrap">
      <RouterLink class="brand" :to="enlace('portada', portada ? 'inicio' : '')" @click="cerrarMenu">
        <!-- Símbolo como imagen (decorativo: el nombre ya está en texto, que se traduce y se lee bien) -->
        <img class="brand-simbolo" src="/logo/festes-illes-simbolo.svg" alt="" width="40" height="40" />
        <span class="brand-texto">Festes Illes<span>{{ t('marca.lugar') }}</span></span>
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
        <RouterLink v-for="s in secciones" :key="s.ancla" :to="enlace('portada', s.ancla)" @click="cerrarMenu">{{ t(s.texto) }}</RouterLink>
        <SelectorIdioma />
        <RouterLink class="nav-cta" :to="enlace('presupuesto')" @click="cerrarMenu">{{ t('nav.reservar') }} <span aria-hidden="true">↗</span></RouterLink>
      </nav>
    </header>
    </div>
  </div>
</template>
