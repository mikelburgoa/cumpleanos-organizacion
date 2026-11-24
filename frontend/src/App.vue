<template>
  <header>
    <RouterLink to="/">🎉 Cumpleaños</RouterLink>
  </header>
  <main>
    <RouterView />
  </main>
</template>

<style>
body { margin: 0; font-family: system-ui, sans-serif; }
header { padding: 1rem 2rem; border-bottom: 1px solid #eee; }
header a { text-decoration: none; font-weight: 700; color: inherit; }
main { padding: 2rem; }
</style>
