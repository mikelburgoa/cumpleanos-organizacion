<script setup>
import { useI18n } from 'vue-i18n'
import { FIESTAS_RECIENTES } from '../../data/portada'
import { CONTACTO } from '../../data/sitio'

const { t, locale } = useI18n()
</script>

<template>
  <section class="recent-section section-pad" aria-labelledby="titulo-recientes">
    <div class="recent-heading">
      <div>
        <p class="eyebrow">{{ t('recientes.antetitulo') }}</p>
        <h2 id="titulo-recientes">{{ t('recientes.titulo') }}</h2>
      </div>
      <a :href="CONTACTO.instagram" target="_blank" rel="noopener noreferrer">{{ t('recientes.instagram') }} <span aria-hidden="true">↗</span></a>
    </div>
    <div class="recent-grid">
      <figure v-for="(fiesta, i) in FIESTAS_RECIENTES" :key="i" class="recent-card">
        <div role="img" :aria-label="fiesta.alt[locale]" :style="{ backgroundImage: `url(${fiesta.imagen})` }" />
        <figcaption><p>{{ fiesta.pie[locale] }}</p></figcaption>
      </figure>
    </div>
  </section>
</template>
