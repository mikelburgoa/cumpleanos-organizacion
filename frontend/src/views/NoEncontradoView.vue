<script setup>
import { useEnlaces } from '../composables/enlaces'
import { watch, onMounted, onUnmounted } from 'vue'
import { useI18n } from 'vue-i18n'
import CabeceraSitio from '../components/layout/CabeceraSitio.vue'
import PiePagina from '../components/layout/PiePagina.vue'

const { t, locale } = useI18n()
watch(locale, () => { document.title = t('noEncontrado.tituloPagina') }, { immediate: true })

// Que los buscadores no guarden esta página como si fuera contenido real
let meta
onMounted(() => {
  meta = document.createElement('meta')
  meta.name = 'robots'
  meta.content = 'noindex'
  document.head.appendChild(meta)
})
onUnmounted(() => meta?.remove())
const { enlace } = useEnlaces()
</script>

<template>
  <CabeceraSitio />
  <main class="no-encontrado">
    <div class="no-encontrado-caja">
      <span class="no-encontrado-numero" aria-hidden="true">404</span>
      <p class="eyebrow">{{ t('noEncontrado.antetitulo') }}</p>
      <h1>{{ t('noEncontrado.titulo') }}</h1>
      <p>{{ t('noEncontrado.texto') }}</p>
      <div class="no-encontrado-acciones">
        <RouterLink class="button button-yellow" :to="enlace('portada')">{{ t('noEncontrado.inicio') }} <span aria-hidden="true">↗</span></RouterLink>
        <RouterLink class="button button-borde" :to="enlace('presupuesto')">{{ t('noEncontrado.presupuesto') }} <span aria-hidden="true">↗</span></RouterLink>
      </div>
    </div>
  </main>
  <PiePagina />
</template>
