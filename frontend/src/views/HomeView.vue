<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import UploadModal from '@/components/UploadModal.vue'

const auth = useAuthStore()
const router = useRouter()
const showUpload = ref(false)

function logout() {
  auth.logout()
  router.push('/')
}

// Am.Yo : US07 — jamais de redirection login pour l'upload
function openUpload() {
  showUpload.value = true
}
</script>

<template>
  <main>
    <header>
      <template v-if="auth.isAuthenticated">
        <RouterLink to="/files">Mes fichiers</RouterLink>
        <button type="button" @click="logout">Déconnexion</button>
      </template>
      <template v-else>
        <RouterLink to="/login">Se connecter</RouterLink>
        <RouterLink to="/register">Créer un compte</RouterLink>
      </template>
    </header>

    <h1>Tu veux partager un fichier ?</h1>
    <p class="lead">
      Tu peux envoyer un fichier
      <strong>sans compte</strong>
      : tu reçois un lien de téléchargement. Connecte-toi seulement si tu veux un historique et des
      tags.
    </p>

    <div class="cta">
      <button type="button" class="primary" @click="openUpload">
        {{ auth.isAuthenticated ? 'Ajouter un fichier' : 'Partager un fichier (sans compte)' }}
      </button>
    </div>

    <UploadModal v-model:open="showUpload" />
  </main>
</template>

<style scoped>
header {
  display: flex;
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 0.75rem;
  align-items: center;
  margin-bottom: 2rem;
}
.lead {
  max-width: 36rem;
  color: #333;
}
.cta {
  margin-top: 1.5rem;
}
.primary {
  font-size: 1.05rem;
  padding: 0.6rem 1rem;
}

@media (max-width: 640px) {
  header {
    justify-content: stretch;
    flex-direction: column;
    align-items: stretch;
    gap: 0.5rem;
  }
  header a,
  header button {
    display: block;
    text-align: center;
    padding: 0.55rem 0.75rem;
  }
  .cta .primary {
    width: 100%;
  }
}
</style>
