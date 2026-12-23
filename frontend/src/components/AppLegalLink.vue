<template>
  <p class="ds-legal">
    <RouterLink to="/donnees">Données</RouterLink>
  </p>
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
  color: rgba(255, 255, 255, 0.95);
  text-decoration: underline;
  text-underline-offset: 0.15em;
}

.ds-legal a:hover {
  color: #fff;
}

@media (max-width: 640px) {
  .ds-legal {
    left: 0.85rem;
    bottom: 0.65rem;
  }
}
</style>
