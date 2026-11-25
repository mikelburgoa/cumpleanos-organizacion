<script setup>
import BotonSubir from './components/layout/BotonSubir.vue'
import { useSeo } from './services/seo'

useSeo()
</script>

<template>
  <div id="top" />
  <RouterView />
  <BotonSubir />
</template>
