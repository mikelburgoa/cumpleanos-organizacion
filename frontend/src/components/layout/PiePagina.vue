<script setup>
import { useI18n } from 'vue-i18n'
import { CONTACTO } from '../../data/sitio'

const { t } = useI18n()
const anio = new Date().getFullYear()
</script>

<template>
  <footer class="footer">
    <div class="footer-top">
      <RouterLink class="footer-brand" to="/">Festes amb Marta</RouterLink>
      <div class="footer-contact">
        <span>{{ t('pie.celebramos') }}</span>
        <a :href="`mailto:${CONTACTO.email}`">{{ CONTACTO.email }} <span aria-hidden="true">↗</span></a>
      </div>
      <div class="footer-social">
        <a :href="CONTACTO.instagram" target="_blank" rel="noopener noreferrer">Instagram <span aria-hidden="true">↗</span></a>
        <RouterLink to="/privacidad">{{ t('pie.privacidad') }}</RouterLink>
        <RouterLink to="/aviso-legal">{{ t('pie.avisoLegal') }}</RouterLink>
      </div>
    </div>
    <div class="footer-bottom">
      <span>© {{ anio }} Festes amb Marta</span>
      <span>{{ t('pie.hechoCon') }}</span>
      <a href="#top">{{ t('pie.arriba') }} <span aria-hidden="true">↑</span></a>
    </div>
  </footer>
</template>

<style scoped>
/* En v0 el span del email heredaba el estilo de etiqueta; aquí lo neutralizamos */
.footer-contact a span { font-size: inherit; color: inherit; letter-spacing: 0; text-transform: none; }
</style>
