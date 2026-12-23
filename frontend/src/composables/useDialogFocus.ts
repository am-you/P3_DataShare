import { nextTick, onBeforeUnmount, watch, type Ref } from 'vue'

const FOCUSABLE =
  'a[href], button:not([disabled]), input:not([disabled]):not([tabindex="-1"]), select:not([disabled])'

// Am.Yo : garde le focus clavier dans la fenêtre ouverte, Échap ferme,
// puis le focus revient sur le bouton d'origine
export function useDialogFocus(
  dialog: Ref<HTMLElement | null>,
  isOpen: () => boolean,
  close: () => void,
) {
  let previous: HTMLElement | null = null

  function onKeydown(event: KeyboardEvent) {
    if (event.key === 'Escape') {
      close()
      return
    }
    const root = dialog.value
    if (event.key !== 'Tab' || !root) return

    const items = Array.from(root.querySelectorAll<HTMLElement>(FOCUSABLE))
    const first = items[0]
    const last = items[items.length - 1]
    if (!first || !last) {
      event.preventDefault()
      return
    }
    const active = document.activeElement
    const outside = active === root || !root.contains(active)
    if (event.shiftKey && (outside || active === first)) {
      event.preventDefault()
      last.focus()
    } else if (!event.shiftKey && (outside || active === last)) {
      event.preventDefault()
      first.focus()
    }
  }

  watch(
    isOpen,
    async (open) => {
      if (open) {
        previous = document.activeElement as HTMLElement | null
        document.addEventListener('keydown', onKeydown)
        await nextTick()
        dialog.value?.focus()
      } else {
        document.removeEventListener('keydown', onKeydown)
        await nextTick()
        previous?.focus()
        previous = null
      }
    },
  )

  onBeforeUnmount(() => document.removeEventListener('keydown', onKeydown))
}
