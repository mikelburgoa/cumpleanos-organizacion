<script setup>
import { useEnlaces } from '../../composables/enlaces'
import { useI18n } from 'vue-i18n'

const { t, tm, rt } = useI18n()
const { ancla } = useEnlaces()
</script>

<template>
  <section :id="ancla('tuFiesta')" class="custom-party section-pad">
    <div v-revelar class="custom-heading">
      <p class="eyebrow aqua">{{ t('aMedida.antetitulo') }}</p>
      <h2>{{ t('aMedida.titulo') }}</h2>
    </div>
    <div class="steps-row">
      <article v-for="(paso, i) in tm('aMedida.pasos')" :key="i" v-revelar="i" class="step">
        <span>{{ String(i + 1).padStart(2, '0') }}</span>
        <h3>{{ rt(paso.titulo) }}</h3>
        <p>{{ rt(paso.texto) }}</p>
      </article>
    </div>
    <div v-revelar class="included">
      <h3>{{ t('aMedida.incluyeTitulo') }}</h3>
      <ul class="included-tags">
        <li v-for="(pieza, i) in tm('aMedida.incluye')" :key="i"><span>{{ rt(pieza) }}</span></li>
      </ul>
    </div>
    <div v-revelar class="custom-cta-wrap">
      <a class="button button-yellow custom-cta" :href="`#${ancla('contacto')}`">{{ t('aMedida.boton') }} <span aria-hidden="true">↗</span></a>
    </div>
  </section>
</template>

<style scoped>
.included-tags { list-style: none; margin: 0; padding: 0; }
</style>
