<script setup>
import { useEnlaces } from '../composables/enlaces'
import { ref, reactive, watch, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import estilos from '../assets/reserva.module.css'
import CabeceraSitio from '../components/layout/CabeceraSitio.vue'
import PiePagina from '../components/layout/PiePagina.vue'
import { comprobarInvitacion, enviarOpinion } from '../services/contenido'

const { t, locale } = useI18n()
const route = useRoute()
const token = String(route.params.token || '')

const estado = ref('cargando') // cargando | formulario | invalida | gracias
const nombre = ref('')
const form = reactive({ estrellas: 0, texto: '', autor: '', consiente: false })
const errores = reactive({})
const errorGeneral = ref('')
const enviando = ref(false)

// El enlace lleva un secreto: le pedimos al navegador que no lo envíe a otras webs (Referer)
let metaReferrer
onMounted(async () => {
  metaReferrer = document.createElement('meta')
  metaReferrer.name = 'referrer'
  metaReferrer.content = 'no-referrer'
  document.head.appendChild(metaReferrer)
  try {
    const r = await comprobarInvitacion(token)
    nombre.value = r.nombre
    estado.value = 'formulario'
  } catch {
    estado.value = 'invalida'
  }
})
onUnmounted(() => metaReferrer?.remove())

watch(locale, () => { document.title = t('opinar.tituloPagina') }, { immediate: true })

function validar() {
  Object.keys(errores).forEach((k) => delete errores[k])
  const largo = form.texto.trim().length
  const autor = form.autor.trim().length
  if (form.estrellas < 1 || form.estrellas > 5) errores.estrellas = t('opinar.errores.estrellas')
  if (largo < 10 || largo > 1000) errores.texto = t('opinar.errores.texto')
  if (autor < 2 || autor > 100) errores.autor = t('opinar.errores.autor')
  if (!form.consiente) errores.consiento = t('opinar.errores.consiento')
  return Object.keys(errores).length === 0
}

async function enviar() {
  errorGeneral.value = ''
  if (!validar()) {
    const primero = ['estrellas', 'texto', 'autor', 'consiento'].find((k) => errores[k])
    nextTick(() => document.getElementById(`op-${primero}`)?.focus())
    return
  }
  enviando.value = true
  try {
    await enviarOpinion(token, { ...form, texto: form.texto.trim(), autor: form.autor.trim(), idioma: locale.value })
    estado.value = 'gracias'
  } catch (e) {
    if (e.status === 404) estado.value = 'invalida'
    else if (e.status === 429) errorGeneral.value = t('opinar.errores.demasiadas')
    else errorGeneral.value = t('opinar.errores.general')
  } finally {
    enviando.value = false
  }
}
const { enlace } = useEnlaces()
</script>

<template>
  <CabeceraSitio />
  <main :class="estilos.privacyPage">
    <p v-if="estado === 'cargando'">{{ t('opinar.cargando') }}</p>

    <template v-else-if="estado === 'invalida'">
      <h1>{{ t('opinar.noValida.titulo') }}</h1>
      <p>{{ t('opinar.noValida.texto') }}</p>
      <RouterLink :to="enlace('portada')" class="enlace-volver">{{ t('opinar.volver') }}</RouterLink>
    </template>

    <template v-else-if="estado === 'gracias'">
      <h1>{{ t('opinar.gracias.titulo') }}</h1>
      <p>{{ t('opinar.gracias.texto') }}</p>
      <RouterLink :to="enlace('portada')" class="enlace-volver">{{ t('opinar.volver') }}</RouterLink>
    </template>

    <template v-else>
      <p class="eyebrow">{{ t('opinar.antetitulo') }}</p>
      <h1>{{ t('opinar.saludo', { nombre }) }}</h1>
      <p>{{ t('opinar.intro') }}</p>

      <form :class="estilos.dialogForm" novalidate @submit.prevent="enviar">
        <fieldset :class="estilos.timeField">
          <legend :class="estilos.timeLegend">{{ t('opinar.estrellas') }}<span :class="estilos.required" aria-hidden="true">*</span></legend>
          <div id="op-estrellas" class="estrellas" role="radiogroup" tabindex="-1" :aria-describedby="errores.estrellas ? 'error-estrellas' : undefined">
            <label v-for="n in 5" :key="n" class="estrella" :class="{ activa: n <= form.estrellas }">
              <input v-model="form.estrellas" type="radio" name="estrellas" :value="n" class="visualmente-oculto" />
              <span aria-hidden="true">★</span>
              <span class="visualmente-oculto">{{ t('opinar.estrella', { n }, n) }}</span>
            </label>
          </div>
          <p v-if="errores.estrellas" id="error-estrellas" :class="estilos.error" role="alert">{{ errores.estrellas }}</p>
        </fieldset>

        <div :class="estilos.field">
          <label :class="estilos.fieldLabel" for="op-texto">{{ t('opinar.texto') }}<span :class="estilos.required" aria-hidden="true">*</span></label>
          <textarea id="op-texto" v-model="form.texto" :class="estilos.textarea" maxlength="1000" required
            :aria-invalid="Boolean(errores.texto)" :aria-describedby="errores.texto ? 'ayuda-texto error-texto' : 'ayuda-texto'" />
          <p id="ayuda-texto" :class="estilos.helper">{{ t('opinar.textoAyuda') }}</p>
          <p v-if="errores.texto" id="error-texto" :class="estilos.error" role="alert">{{ errores.texto }}</p>
        </div>

        <div :class="estilos.field">
          <label :class="estilos.fieldLabel" for="op-autor">{{ t('opinar.autor') }}<span :class="estilos.required" aria-hidden="true">*</span></label>
          <input id="op-autor" v-model="form.autor" :class="estilos.input" type="text" maxlength="100" required
            :aria-invalid="Boolean(errores.autor)" :aria-describedby="errores.autor ? 'ayuda-autor error-autor' : 'ayuda-autor'" />
          <p id="ayuda-autor" :class="estilos.helper">{{ t('opinar.autorAyuda') }}</p>
          <p v-if="errores.autor" id="error-autor" :class="estilos.error" role="alert">{{ errores.autor }}</p>
        </div>

        <div>
          <div :class="estilos.privacyRow">
            <input id="op-consiento" v-model="form.consiente" :class="estilos.checkbox" type="checkbox" required
              :aria-invalid="Boolean(errores.consiento)" :aria-describedby="errores.consiento ? 'error-consiento' : undefined" />
            <label for="op-consiento">{{ t('opinar.consiento') }}</label>
          </div>
          <p v-if="errores.consiento" id="error-consiento" :class="estilos.error" role="alert">{{ errores.consiento }}</p>
        </div>

        <p v-if="errorGeneral" :class="estilos.formError" role="alert">{{ errorGeneral }}</p>
        <button :class="estilos.submitButton" type="submit" :disabled="enviando">{{ enviando ? t('opinar.enviando') : t('opinar.enviar') }}</button>
      </form>
    </template>
  </main>
  <PiePagina />
</template>

<style scoped>
.estrellas { display: flex; gap: 6px; }
.estrella { cursor: pointer; font-size: 36px; line-height: 1; color: #d9d4c7; min-width: 44px; min-height: 44px; display: grid; place-items: center; }
.estrella.activa { color: var(--yellow); }
.estrella:focus-within { outline: 3px solid var(--teal); outline-offset: 2px; border-radius: 4px; }
.visualmente-oculto { position: absolute; width: 1px; height: 1px; overflow: hidden; clip: rect(0 0 0 0); white-space: nowrap; }
.enlace-volver { display: inline-block; margin-top: 12px; }
</style>
