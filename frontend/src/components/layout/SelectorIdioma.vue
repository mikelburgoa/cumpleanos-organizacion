<script setup>
import { useI18n } from 'vue-i18n'
import { cambiarIdioma } from '../../i18n'

const { locale, t } = useI18n()
</script>

<template>
  <div class="language" role="group" :aria-label="t('nav.idioma')">
    <button type="button" class="lang-btn" :aria-pressed="locale === 'es'" lang="es" @click="cambiarIdioma('es')">ES</button>
    <span aria-hidden="true">/</span>
    <button type="button" class="lang-btn" :aria-pressed="locale === 'ca'" lang="ca" @click="cambiarIdioma('ca')">CA</button>
  </div>
</template>

<style scoped>
.lang-btn { background: none; border: 0; padding: 8px 2px; color: inherit; cursor: pointer; font-size: 11px; }
.lang-btn[aria-pressed='true'] { color: var(--cream); font-weight: 700; }
</style>
