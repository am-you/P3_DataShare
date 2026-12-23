<script setup lang="ts">
import { ref } from 'vue'
import AppHeader from '@/components/AppHeader.vue'
import { useAuthStore } from '@/stores/auth'
import { api } from '@/api/client'

const auth = useAuthStore()
const exportError = ref<string | null>(null)

async function downloadExport() {
  exportError.value = null
  try {
    const { data } = await api.get('/account')
    const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = 'datashare-donnees.json'
    link.click()
    URL.revokeObjectURL(url)
  } catch {
    exportError.value = 'Impossible de télécharger vos données'
  }
}
</script>

<template>
  <div class="ds-page">
    <AppHeader />
    <main class="ds-main">
      <section class="ds-card privacy-card">
        <h1>Données</h1>
        <p>
          Nous utilisons vos informations seulement pour faire fonctionner DataShare : créer votre compte,
          vous connecter, et partager un fichier avec un lien.
        </p>
        <p>
          Nous gardons votre <strong>email</strong> pour le compte. Nous gardons les
          <strong>fichiers</strong> que vous envoyez pendant la durée que vous choisissez, au plus
          <strong>7 jours</strong>. Après cela, le lien ne fonctionne plus. Le fichier est retiré
          du serveur lors du nettoyage de la nuit.
        </p>
        <p>
          Si vous avez un compte, le nom, la taille et les dates du fichier restent visibles dans
          votre historique, jusqu’à ce que vous les supprimiez. Pour un envoi sans compte, tout est
          effacé.
        </p>
        <p>
          Pas de publicité. Nous ne revendons pas vos données. Vous restez connecté seulement tant
          que l’onglet est ouvert. Nous n’utilisons pas de cookie pour vous suivre.
        </p>
        <p>
          Vous pouvez télécharger un petit fichier avec votre email et la liste de vos fichiers.
          Le contenu des fichiers n’y figure pas. Vous pouvez aussi supprimer votre compte quand vous le souhaitez.
        </p>
        <p v-if="auth.isAuthenticated">
          <button type="button" class="btn-peach" @click="downloadExport">Télécharger mes données</button>
          ·
          <RouterLink to="/files">Supprimer mon compte</RouterLink>
        </p>
        <p v-else>
          Pour télécharger vos données ou supprimer votre compte,
          <RouterLink to="/login">connectez-vous</RouterLink>.
        </p>
        <p v-if="exportError" class="ds-error" role="alert">{{ exportError }}</p>
        <p class="back">
          <RouterLink to="/">← Retour</RouterLink>
        </p>
      </section>
    </main>
  </div>
</template>

<style scoped>
.privacy-card {
  display: grid;
  gap: 0.85rem;
  width: min(32rem, 100%);
  text-align: left;
}

h1 {
  text-align: center;
  margin-bottom: 0.25rem;
}

p {
  margin: 0;
  color: var(--ds-ink-soft);
  font-size: 0.95rem;
}

p a {
  text-decoration: underline;
}

.back {
  margin-top: 0.35rem;
  text-align: center;
}

.back a {
  font-weight: 600;
}
</style>
