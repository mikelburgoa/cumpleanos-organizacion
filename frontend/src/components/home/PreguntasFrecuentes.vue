<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useEnlaces } from '../../composables/enlaces'
import { obtenerPreguntas } from '../../services/contenido'

const { t, locale } = useI18n()
const { ancla } = useEnlaces()
const preguntas = ref([])

onMounted(async () => {
  try { preguntas.value = await obtenerPreguntas() } catch { preguntas.value = [] }
})

const lista = computed(() => preguntas.value.map((p) => locale.value === 'ca'
  ? { pregunta: p.preguntaCa, respuesta: p.respuestaCa }
  : { pregunta: p.preguntaEs, respuesta: p.respuestaEs }))

// Datos estructurados (FAQPage) para que Google pueda mostrar las preguntas en los resultados.
// Se escribe como texto (no como HTML) y escapando "<": el contenido viene del panel.
let datos = null
watch(lista, (l) => {
  datos?.remove()
  datos = null
  if (!l.length) return
  datos = document.createElement('script')
  datos.type = 'application/ld+json'
  datos.textContent = JSON.stringify({
    '@context': 'https://schema.org',
    '@type': 'FAQPage',
    mainEntity: l.map((q) => ({ '@type': 'Question', name: q.pregunta, acceptedAnswer: { '@type': 'Answer', text: q.respuesta } }))
  }).replace(/</g, '\\u003c')
  document.head.appendChild(datos)
})
onUnmounted(() => datos?.remove())
</script>

<template>
  <section v-if="lista.length" :id="ancla('preguntas')" class="faq section-pad" aria-labelledby="titulo-faq">
    <div v-revelar class="faq-cabecera">
      <p class="eyebrow">{{ t('faq.antetitulo') }}</p>
      <h2 id="titulo-faq">{{ t('faq.titulo') }}</h2>
      <p class="faq-texto">{{ t('faq.texto') }}</p>
    </div>
    <div v-revelar="2" class="faq-lista">
      <!-- <details> nativo: se abre con teclado y lectores de pantalla sin código extra. El texto lo escapa Vue. -->
      <details v-for="(q, i) in lista" :key="i" class="faq-item">
        <summary>{{ q.pregunta }}<span class="faq-signo" aria-hidden="true"></span></summary>
        <p>{{ q.respuesta }}</p>
      </details>
    </div>
  </section>
</template>

<style scoped>
.faq { max-width: 1300px; margin: 0 auto; padding-top: 110px; padding-bottom: 110px; display: grid; grid-template-columns: minmax(260px, .8fr) 1.2fr; gap: clamp(40px, 7vw, 110px); align-items: start; }
.faq-cabecera .eyebrow { margin-bottom: 20px; }
h2 { font: 400 clamp(44px, 5.2vw, 66px)/1 'Young Serif', serif; letter-spacing: -.05em; margin: 0 0 22px; color: var(--navy); }
.faq-texto { max-width: 340px; font-size: 15px; line-height: 1.75; color: var(--muted); margin: 0; }
.faq-lista { border-top: 1px solid rgba(11, 46, 79, .22); }
.faq-item { border-bottom: 1px solid rgba(11, 46, 79, .22); }
summary { list-style: none; display: flex; align-items: center; justify-content: space-between; gap: 24px; min-height: 64px; padding: 18px 0; cursor: pointer; font: 400 clamp(19px, 1.7vw, 23px)/1.3 'Young Serif', serif; letter-spacing: -.02em; color: var(--navy); }
summary::-webkit-details-marker { display: none; }
summary:hover { color: var(--teal); }
summary:focus-visible { outline: 3px solid var(--teal); outline-offset: 4px; }
.faq-signo { position: relative; flex: 0 0 18px; height: 18px; }
.faq-signo::before, .faq-signo::after { content: ''; position: absolute; left: 0; top: 8px; width: 18px; height: 2px; background: var(--teal); transition: transform .2s ease; }
.faq-signo::after { transform: rotate(90deg); }
.faq-item[open] .faq-signo::after { transform: rotate(0); }
.faq-item p { margin: 0 0 22px; max-width: 640px; font-size: 15px; line-height: 1.75; color: var(--muted); white-space: pre-line; }
@media (max-width: 860px) { .faq { grid-template-columns: 1fr; padding-top: 80px; padding-bottom: 80px; } }
@media (prefers-reduced-motion: reduce) { .faq-signo::before, .faq-signo::after { transition: none; } }
</style>
