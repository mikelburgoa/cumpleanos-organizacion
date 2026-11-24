<script setup>
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { IMAGENES, OPINIONES, MIN_OPINIONES } from '../../data/portada'

const { t } = useI18n()
const actual = ref(0)
const opinion = computed(() => OPINIONES[actual.value])
const total = OPINIONES.length
const dosDigitos = (n) => String(n).padStart(2, '0')

const anterior = () => { actual.value = (actual.value - 1 + total) % total }
const siguiente = () => { actual.value = (actual.value + 1) % total }
</script>

<template>
  <!-- Solo se muestra cuando ya hay suficientes opiniones reales -->
  <section v-if="total >= MIN_OPINIONES" id="opiniones" class="testimonial section-pad">
    <div class="family-photo" role="img" :aria-label="t('opiniones.fotoAlt')" :style="{ backgroundImage: `url(${IMAGENES.familia})` }">
      <span>{{ t('opiniones.fotoPie') }}</span>
    </div>
    <div class="quote-panel">
      <p class="eyebrow">{{ t('opiniones.antetitulo') }}</p>
      <div class="stars" role="img" :aria-label="t('opiniones.estrellas', { n: opinion.estrellas })">{{ '★'.repeat(opinion.estrellas) }}</div>
      <blockquote aria-live="polite">“{{ opinion.texto }}”</blockquote>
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
