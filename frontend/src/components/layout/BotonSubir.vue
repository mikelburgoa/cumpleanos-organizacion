<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
const route = useRoute()
const bajado = ref(false)
const alDesplazar = () => { bajado.value = window.scrollY > 700 }

onMounted(() => { alDesplazar(); window.addEventListener('scroll', alDesplazar, { passive: true }) })
onUnmounted(() => window.removeEventListener('scroll', alDesplazar))

// En el panel de administración no hace falta
const visible = computed(() => bajado.value && !route.path.startsWith('/admin'))

function subir() {
  const reducir = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
  window.scrollTo({ top: 0, behavior: reducir ? 'auto' : 'smooth' })
  // Para quien navega con teclado: el foco vuelve al principio de la página
  document.querySelector('.brand')?.focus({ preventScroll: true })
}
</script>

<template>
  <Transition name="subir">
    <button v-if="visible" type="button" class="boton-subir" :aria-label="t('pie.arriba')" @click="subir">
      <span aria-hidden="true">↑</span>
    </button>
  </Transition>
</template>
