<script setup>
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { cambiarIdioma } from '../../i18n'
import { rutaDe, traducirHash } from '../../router/paginas'

const { locale, t } = useI18n()
const route = useRoute()
const router = useRouter()

// En una página pública se va a su versión en el otro idioma (/presupuesto <-> /ca/pressupost)
function elegir(idioma) {
  cambiarIdioma(idioma)
  if (route.meta.pagina) router.push(rutaDe(route.meta.pagina, idioma, traducirHash(route.hash, idioma)))
}
</script>

<template>
  <div class="language" role="group" :aria-label="t('nav.idioma')">
    <button type="button" class="lang-btn" :aria-pressed="locale === 'es'" lang="es" @click="elegir('es')">ES</button>
    <span aria-hidden="true">/</span>
    <button type="button" class="lang-btn" :aria-pressed="locale === 'ca'" lang="ca" @click="elegir('ca')">CA</button>
  </div>
</template>

<style scoped>
.lang-btn { background: none; border: 0; padding: 8px 2px; color: inherit; cursor: pointer; font-size: 11px; }
.lang-btn[aria-pressed='true'] { color: var(--cream); font-weight: 700; }
</style>
