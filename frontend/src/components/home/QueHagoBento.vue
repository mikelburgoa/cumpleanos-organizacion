<script setup>
import { useEnlaces } from '../../composables/enlaces'
import { useI18n } from 'vue-i18n'
import { IMAGENES } from '../../data/portada'

const { t, tm, rt } = useI18n()
const { ancla } = useEnlaces()
</script>

<template>
  <section :id="ancla('queHago')" class="what section-pad">
    <div v-revelar class="section-heading">
      <p class="eyebrow">{{ t('queHago.antetitulo') }}</p>
      <h2>{{ t('queHago.tituloInicio') }} <span>{{ t('queHago.tituloDestacado') }}</span></h2>
      <p class="heading-note">{{ t('queHago.nota') }}</p>
    </div>

    <div class="bento">
      <article v-revelar :id="ancla('sobreMi')" class="about-card">
        <div class="about-card-copy">
          <p class="eyebrow light">{{ t('queHago.sobreMi.antetitulo') }}</p>
          <h3>{{ t('queHago.sobreMi.titulo') }}</h3>
          <p>{{ t('queHago.sobreMi.texto') }}</p>
          <div class="about-facts">
            <span v-for="(dato, i) in tm('queHago.sobreMi.datos')" :key="i">{{ rt(dato) }}</span>
          </div>
        </div>
      </article>

      <article v-revelar="1" class="one-card">
        <strong>{{ t('queHago.una.numero') }}</strong>
        <p>{{ t('queHago.una.linea1') }}<br /><b>{{ t('queHago.una.linea2') }}</b></p>
        <span class="sun-mark" aria-hidden="true">✳</span>
      </article>

      <article v-revelar="2" class="service-card games">
        <span class="card-index">02</span>
        <h3>{{ t('queHago.juegos.titulo') }}</h3>
        <p>{{ t('queHago.juegos.texto') }}</p>
        <span class="line-art" aria-hidden="true">✳</span>
      </article>

      <article v-revelar="1" class="bento-photo card-photo">
        <div class="photo-shade" />
        <div class="bento-photo-copy">
          <span class="eyebrow light">{{ t('queHago.decoracion.antetitulo') }}</span>
          <h3>{{ t('queHago.decoracion.titulo') }}</h3>
          <p>{{ t('queHago.decoracion.texto') }}</p>
        </div>
      </article>

      <article v-revelar="1" class="service-card snack">
        <span class="card-index">03</span>
        <h3>{{ t('queHago.merienda.titulo') }}</h3>
        <p>{{ t('queHago.merienda.texto') }}</p>
        <img class="snack-photo" :src="IMAGENES.merienda" :alt="t('queHago.merienda.alt')" loading="lazy" />
      </article>

      <article v-revelar="2" class="place-card">
        <span class="card-index">04</span>
        <p>{{ t('queHago.lugar.antetitulo') }}</p>
        <h3>{{ t('queHago.lugar.titulo') }}</h3>
        <span>{{ t('queHago.lugar.texto') }}</span>
        <span class="place-stamp" aria-hidden="true">MENORCA<br />39° 57′ N</span>
      </article>
    </div>
  </section>
</template>

<style scoped>
/* En v0 era un div con imagen de fondo; aquí es un <img> real (accesible y con carga diferida) */
.snack-photo { object-fit: cover; }
</style>
