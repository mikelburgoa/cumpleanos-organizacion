<script setup>
import DialogoConfirmar from './components/admin/DialogoConfirmar.vue'
import BotonSubir from './components/layout/BotonSubir.vue'
import { useSeo } from './services/seo'

useSeo()
</script>

<template>
  <div id="top" />
  <RouterView />
  <DialogoConfirmar />
  <BotonSubir />
</template>
