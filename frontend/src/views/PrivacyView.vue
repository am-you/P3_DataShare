<script setup lang="ts">
import AppHeader from '@/components/AppHeader.vue'
</script>

<template>
  <div class="ds-page">
    <AppHeader />
    <main class="ds-main">
      <section class="ds-card privacy-card">
        <h1>Données</h1>
        <p>
          DataShare traite ton <strong>email</strong> pour le compte (inscription, connexion,
          historique) et les <strong>fichiers</strong> que tu déposes pour permettre le partage via
          un lien.
        </p>
        <p>
          Les fichiers sont conservés au maximum <strong>7 jours</strong> (selon l’expiration
          choisie), puis purgés. Pas de publicité ni de revente de données.
        </p>
        <p>
          Stockage : base Postgres et fichiers sur le serveur de l’application. Session : jeton JWT
          dans le navigateur, effacé à la fermeture de l’onglet. Pas de cookie de tracking.
        </p>
        <p>
          Tu peux <strong>supprimer ton compte</strong> et tes fichiers à tout moment depuis
          <RouterLink to="/files">Mon espace</RouterLink>
          (« Supprimer mon compte »).
        </p>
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

.back {
  margin-top: 0.35rem;
  text-align: center;
}

.back a {
  font-weight: 600;
}
</style>
