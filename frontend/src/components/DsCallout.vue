<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    tone?: 'info' | 'warning' | 'error'
  }>(),
  { tone: 'info' },
)

const liveRole = computed(() => (props.tone === 'error' ? 'alert' : 'status'))
</script>

<template>
  <div class="callout" :class="`is-${tone}`" :role="liveRole">
    <span class="mark" aria-hidden="true">
      <template v-if="tone === 'info'">i</template>
      <template v-else-if="tone === 'warning'">!</template>
      <template v-else>!</template>
    </span>
    <div class="body"><slot /></div>
  </div>
</template>

<style scoped>
.callout {
  display: flex;
  align-items: flex-start;
  gap: 0.65rem;
  padding: 0.7rem 0.85rem;
  border-radius: 0.55rem;
  border: 1px solid transparent;
  font-size: 0.9rem;
  text-align: left;
}

.mark {
  width: 1.25rem;
  height: 1.25rem;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 0.75rem;
  font-weight: 700;
  flex-shrink: 0;
  margin-top: 0.05rem;
}

.is-info {
  background: var(--ds-info-bg);
  border-color: var(--ds-info-bd);
  color: #1e4f84;
}

.is-info .mark {
  background: #2f80ed;
  color: #fff;
}

.is-warning {
  background: var(--ds-warn-bg);
  border-color: var(--ds-warn-bd);
  color: #8a5a12;
}

.is-warning .mark {
  background: #f2a73b;
  color: #fff;
  border-radius: 0.2rem;
}

.is-error {
  background: var(--ds-err-bg);
  border-color: var(--ds-err-bd);
  color: #8f1f1f;
}

.is-error .mark {
  background: #e25555;
  color: #fff;
}

.body {
  min-width: 0;
  flex: 1;
}
</style>
