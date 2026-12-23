<script setup lang="ts">
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

defineProps<{
  menu?: boolean
}>()

const emit = defineEmits<{
  menu: []
}>()

const auth = useAuthStore()
const route = useRoute()

const onFiles = () => route.name === 'files'
</script>

<template>
  <header class="ds-header">
    <div class="left">
      <button
        v-if="menu"
        type="button"
        class="icon-btn"
        aria-label="Ouvrir le menu"
        @click="emit('menu')"
      >
        <span class="burger" aria-hidden="true" />
      </button>
      <RouterLink class="brand" to="/" aria-label="DataShare — accueil">DataShare</RouterLink>
    </div>

    <nav class="right" aria-label="Compte">
      <template v-if="auth.isAuthenticated">
        <RouterLink v-if="!onFiles()" class="header-btn" to="/files">Mon espace</RouterLink>
      </template>
      <RouterLink v-else class="header-btn" to="/login">Se connecter</RouterLink>
    </nav>
  </header>
</template>

<style scoped>
.ds-header {
  height: var(--ds-header-h);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  padding: 0 clamp(1rem, 3vw, 1.75rem);
  background: transparent;
  color: var(--ds-ink);
  position: relative;
  z-index: 40;
  animation: ds-fade 0.4s var(--ds-ease) both;
}

.left,
.right {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  min-width: 0;
}

.brand {
  font-weight: 700;
  font-size: 1.2rem;
  letter-spacing: -0.03em;
  text-decoration: none !important;
  color: var(--ds-ink);
}

.header-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 2.15rem;
  padding: 0.4rem 0.95rem;
  border-radius: 0.45rem;
  background: var(--ds-ink);
  color: #fff !important;
  font-weight: 600;
  font-size: 0.88rem;
  text-decoration: none !important;
  white-space: nowrap;
}

.header-btn:hover {
  opacity: 0.92;
  text-decoration: none !important;
}

.icon-btn {
  width: 2.25rem;
  height: 2.25rem;
  padding: 0;
  border-radius: 0.5rem;
  background: transparent;
  color: var(--ds-ink);
  display: grid;
  place-items: center;
}

.icon-btn:hover {
  background: rgba(255, 255, 255, 0.35);
  transform: none;
}

.burger {
  width: 1.05rem;
  height: 2px;
  background: var(--ds-ink);
  display: block;
  position: relative;
  border-radius: 2px;
}

.burger::before,
.burger::after {
  content: '';
  position: absolute;
  left: 0;
  width: 100%;
  height: 2px;
  background: var(--ds-ink);
  border-radius: 2px;
}

.burger::before {
  top: -5px;
}

.burger::after {
  top: 5px;
}
</style>
