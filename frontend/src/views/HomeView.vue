<script setup lang="ts">
import { ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import AppHeader from '@/components/AppHeader.vue'
import AppLegalLink from '@/components/AppLegalLink.vue'
import IconCloudUpload from '@/components/icons/IconCloudUpload.vue'
import UploadModal from '@/components/UploadModal.vue'

const auth = useAuthStore()
const showUpload = ref(false)

// Am.Yo : US07 — jamais de redirection login pour l'upload
function openUpload() {
  showUpload.value = true
}
</script>

<template>
  <div class="ds-page">
    <AppHeader />

    <main class="ds-main home">
      <h1>Vous voulez partager un fichier ?</h1>

      <button
        type="button"
        class="cloud-cta"
        @click="openUpload"
      >
        <span class="halo" aria-hidden="true" />
        <span class="core" aria-hidden="true">
          <IconCloudUpload class="cloud" />
        </span>
        <span class="sr-only">
          {{ auth.isAuthenticated ? 'Ajouter un fichier' : 'Partager un fichier (sans compte)' }}
        </span>
      </button>
    </main>

    <AppLegalLink />
    <UploadModal v-model:open="showUpload" />
  </div>
</template>

<style scoped>
.home {
  text-align: center;
  gap: 1.75rem;
}

h1 {
  color: var(--ds-ink);
  max-width: 16rem;
  margin: 0;
  font-size: clamp(1.45rem, 3.8vw, 1.9rem);
}

.cloud-cta {
  position: relative;
  width: min(7.5rem, 38vw);
  aspect-ratio: 1;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: transparent;
  display: grid;
  place-items: center;
  animation: ds-rise 0.55s var(--ds-ease) both;
}

.cloud-cta:hover {
  transform: scale(1.04);
}

.halo {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  background: rgba(45, 41, 38, 0.22);
}

.core {
  position: relative;
  z-index: 1;
  width: 72%;
  aspect-ratio: 1;
  border-radius: 50%;
  background: var(--ds-ink);
  display: grid;
  place-items: center;
  color: #fff;
  box-shadow: 0 10px 28px rgba(45, 41, 38, 0.28);
}

.cloud {
  width: 1.85rem;
  height: 1.85rem;
  color: #fff;
}
</style>
