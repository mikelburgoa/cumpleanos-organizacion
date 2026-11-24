<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'

const { t, tm, rt } = useI18n()
// Se duplica la lista para que la animación sea un bucle continuo
const tematicas = computed(() => {
  const lista = tm('tematicas.lista').map((m) => rt(m))
  return [...lista, ...lista]
})
</script>

<template>
  <div class="marquee" role="region" :aria-label="t('tematicas.label')">
    <div class="marquee-track">
      <span
        v-for="(tema, i) in tematicas"
        :key="i"
        class="theme"
        :aria-hidden="i >= tematicas.length / 2 ? 'true' : undefined"
      >{{ tema }}<b aria-hidden="true">✦</b></span>
    </div>
  </div>
</template>
