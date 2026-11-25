<script setup>
import { useEnlaces } from '../../composables/enlaces'
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { IMAGENES, MIN_OPINIONES } from '../../data/portada'
import { obtenerOpiniones } from '../../services/contenido'

const { t } = useI18n()
const opiniones = ref([])
const actual = ref(0)

onMounted(async () => {
  try { opiniones.value = await obtenerOpiniones() } catch { opiniones.value = [] }
})

const total = computed(() => opiniones.value.length)
const opinion = computed(() => opiniones.value[actual.value])
const dosDigitos = (n) => String(n).padStart(2, '0')
const anterior = () => { actual.value = (actual.value - 1 + total.value) % total.value }
const siguiente = () => { actual.value = (actual.value + 1) % total.value }
const { ancla } = useEnlaces()
</script>

<template>
  <!-- Solo se muestra cuando ya hay suficientes opiniones reales y aprobadas -->
  <section v-if="total >= MIN_OPINIONES" :id="ancla('opiniones')" class="testimonial section-pad">
    <div v-revelar class="family-photo" role="img" :aria-label="t('opiniones.fotoAlt')" :style="{ backgroundImage: `url(${IMAGENES.familia})` }">
      <span>{{ t('opiniones.fotoPie') }}</span>
    </div>
    <div v-revelar="2" class="quote-panel">
      <p class="eyebrow">{{ t('opiniones.antetitulo') }}</p>
      <div class="stars" role="img" :aria-label="t('opiniones.estrellas', { n: opinion.estrellas })">{{ '★'.repeat(opinion.estrellas) }}</div>
      <!-- Las opiniones se muestran tal como las escribió la familia (no se traducen) y Vue escapa el texto -->
      <blockquote aria-live="polite" :lang="opinion.idioma">“{{ opinion.texto }}”</blockquote>
      <p class="quote-author">{{ opinion.autor }}</p>
      <div class="quote-controls">
        <span>{{ dosDigitos(actual + 1) }} <i>/</i> {{ dosDigitos(total) }}</span>
        <div>
          <button type="button" :aria-label="t('opiniones.anterior')" @click="anterior">←</button>
          <button type="button" :aria-label="t('opiniones.siguiente')" @click="siguiente">→</button>
        </div>
      </div>
    </div>
  </section>
</template>
