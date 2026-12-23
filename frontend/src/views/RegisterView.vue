<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import AppHeader from '@/components/AppHeader.vue'
import AppLegalLink from '@/components/AppLegalLink.vue'

const auth = useAuthStore()
const router = useRouter()

const email = ref('')
const password = ref('')
const passwordConfirm = ref('')
const localError = ref<string | null>(null)

async function onSubmit() {
  localError.value = null
  if (password.value !== passwordConfirm.value) {
    localError.value = 'Les mots de passe ne correspondent pas'
    return
  }
  if (password.value.length < 8) {
    localError.value = 'Le mot de passe doit faire au moins 8 caractères'
    return
  }
  try {
    await auth.register(email.value, password.value)
    await auth.login(email.value, password.value)
    await router.push('/')
  } catch {
    // message déjà dans auth.error
  }
}
</script>

<template>
  <div class="ds-page">
    <AppHeader />
    <main class="ds-main">
      <section class="ds-card auth-card">
        <h1>Créer un compte</h1>
        <form @submit.prevent="onSubmit">
          <label>
            Email
            <input v-model="email" type="email" autocomplete="username" required />
          </label>
          <label>
            Mot de passe
            <input v-model="password" type="password" autocomplete="new-password" required />
          </label>
          <label>
            Vérification du mot de passe
            <input v-model="passwordConfirm" type="password" autocomplete="new-password" required />
          </label>
          <p v-if="localError || auth.error" class="ds-error" role="alert">{{ localError || auth.error }}</p>
          <p class="switch">
            <RouterLink to="/login">J'ai déjà un compte</RouterLink>
          </p>
          <button type="submit" class="btn-peach" :disabled="auth.loading">Créer mon compte</button>
        </form>
      </section>
    </main>
    <AppLegalLink />
  </div>
</template>

<style scoped>
.auth-card {
  display: grid;
  gap: 1rem;
  text-align: center;
}

form {
  display: grid;
  gap: 0.85rem;
  text-align: left;
}

.switch {
  margin: 0;
  text-align: center;
  font-size: 0.92rem;
}

.switch a {
  font-weight: 600;
  color: var(--ds-orange);
}
</style>
