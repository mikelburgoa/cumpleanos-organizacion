<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { enlaceWhatsapp } from '../../data/sitio'

const { t } = useI18n()
const whatsappConMensaje = computed(() => enlaceWhatsapp(t('contacto.whatsappMensaje')))
const whatsapp = enlaceWhatsapp()
</script>

<template>
  <section id="contacto" class="contact section-pad">
    <div class="contact-card">
      <div class="contact-sun" aria-hidden="true" />
      <div class="contact-copy">
        <p class="eyebrow aqua">{{ t('contacto.antetitulo') }}</p>
        <h2>{{ t('contacto.tituloInicio') }}<br /><em>{{ t('contacto.tituloDestacado') }}</em></h2>
      </div>
      <div class="contact-info">
        <p>{{ t('contacto.texto') }}</p>
        <div class="contact-actions">
          <!-- Cuando exista la página /presupuesto, este botón llevará allí -->
          <a class="button button-yellow" :href="whatsappConMensaje" target="_blank" rel="noopener noreferrer">{{ t('contacto.boton') }} <span aria-hidden="true">↗</span></a>
          <a class="whatsapp-link" :href="whatsapp" target="_blank" rel="noopener noreferrer">{{ t('contacto.whatsapp') }} <span aria-hidden="true">↗</span></a>
        </div>
      </div>
      <span class="contact-scribble" aria-hidden="true">{{ t('contacto.nota1') }}<br />{{ t('contacto.nota2') }}</span>
    </div>
  </section>
</template>
