<template>
  <footer class="ds-legal">
    <RouterLink to="/donnees">Données</RouterLink>
  </footer>
</template>

<style scoped>
.ds-legal {
  position: absolute;
  left: 1.1rem;
  bottom: 0.85rem;
  margin: 0;
  font-size: 0.82rem;
  font-weight: 600;
  z-index: 5;
}

.ds-legal a {
  color: var(--ds-ink);
  text-decoration: underline;
  text-underline-offset: 0.15em;
}

@media (max-width: 640px) {
  .ds-legal {
    left: 0.85rem;
    bottom: 0.65rem;
  }
}
</style>
