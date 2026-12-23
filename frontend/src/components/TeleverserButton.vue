<script setup lang="ts">
import IconCloudUpload from '@/components/icons/IconCloudUpload.vue'

withDefaults(
  defineProps<{
    label?: string
    variant?: 'peach' | 'dark' | 'outline'
    disabled?: boolean
    type?: 'button' | 'submit'
  }>(),
  {
    label: 'Téléverser',
    variant: 'peach',
    disabled: false,
    type: 'button',
  },
)

defineEmits<{
  click: [MouseEvent]
}>()
</script>

<template>
  <button
    :type="type"
    class="televerser"
    :class="[`is-${variant}`, { 'is-disabled': disabled }]"
    :disabled="disabled"
    @click="$emit('click', $event)"
  >
    <IconCloudUpload class="ico" />
    <span class="label">{{ label }}</span>
  </button>
</template>

<style scoped>
.televerser {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.55rem;
  min-height: 2.85rem;
  padding: 0.7rem 1.2rem;
  border-radius: 0.55rem;
  border: 1.5px solid transparent;
  font-weight: 700;
  font-size: 0.95rem;
  line-height: 1;
  width: 100%;
  transform: none;
}

.televerser:hover:not(:disabled) {
  transform: translateY(-1px);
}

.ico {
  width: 1.2rem;
  height: 1.2rem;
}

.is-peach {
  background: var(--ds-peach-btn);
  color: var(--ds-orange);
}

.is-peach:hover:not(:disabled) {
  background: #efb894;
}

.is-outline {
  background: #fff;
  color: var(--ds-orange);
  border-color: var(--ds-orange);
}

.is-dark {
  background: var(--ds-ink);
  color: #fff;
}

.is-disabled,
.televerser:disabled {
  background: #ececec;
  color: #a3a3a3;
  border-color: transparent;
  opacity: 1;
  cursor: not-allowed;
  transform: none;
}
</style>
