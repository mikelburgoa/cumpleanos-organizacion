<script setup>
import { ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { CONTACTO } from '../../data/sitio'
import { obtenerFotos } from '../../services/contenido'

const { t, locale } = useI18n()
const fotos = ref([])

onMounted(async () => {
  try { fotos.value = await obtenerFotos() } catch { fotos.value = [] }
})

const texto = (f, campo) => (locale.value === 'ca' ? f[`${campo}Ca`] : f[`${campo}Es`]) || f[`${campo}Es`]
</script>

<template>
  <!-- Sin fotos subidas desde el panel, la sección no se muestra -->
  <section v-if="fotos.length" class="recent-section section-pad" aria-labelledby="titulo-recientes">
    <div v-revelar class="recent-heading">
      <div>
        <p class="eyebrow">{{ t('recientes.antetitulo') }}</p>
        <h2 id="titulo-recientes">{{ t('recientes.titulo') }}</h2>
      </div>
      <a :href="CONTACTO.instagram" target="_blank" rel="noopener noreferrer">{{ t('recientes.instagram') }} <span aria-hidden="true">↗</span></a>
    </div>
    <div class="recent-grid">
      <figure v-for="(f, i) in fotos" :key="i" v-revelar="i % 3" class="recent-card">
        <img
          class="recent-foto"
          :src="f.url"
          :srcset="`${f.url} 600w, ${f.url2x} 1200w`"
          sizes="(max-width: 640px) 50vw, 33vw"
          :width="f.ancho"
          :height="f.alto"
          :alt="texto(f, 'alt')"
          loading="lazy"
          decoding="async"
        />
        <figcaption v-if="texto(f, 'pie')"><p>{{ texto(f, 'pie') }}</p></figcaption>
      </figure>
    </div>
  </section>
</template>

<style scoped>
/* En v0 era un div con imagen de fondo; un <img> real permite srcset, carga diferida y texto alternativo.
   Tarjetas verticales 4:5: Cloudinary ya entrega la foto recortada centrada en las personas. */
.recent-foto { display: block; width: 100%; height: auto; aspect-ratio: 4 / 5; object-fit: cover; transition: transform .4s; }
.recent-card:hover .recent-foto { transform: scale(.985); }
</style>
