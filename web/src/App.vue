<script setup>
import { onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { state } from './store'
import { closeModal, modal, openModal } from './ui'
import AppSidebar from './components/AppSidebar.vue'
import AppTopbar from './components/AppTopbar.vue'
import LoginScreen from './components/LoginScreen.vue'
import ToastHost from './components/ToastHost.vue'
import ModalHost from './components/ModalHost.vue'
import SearchModal from './components/modals/SearchModal.vue'

const route = useRoute()
const sidebarOpen = ref(false)

watch(() => route.name, () => {
  sidebarOpen.value = false
  window.scrollTo({ top: 0, behavior: 'smooth' })
})

function onKeydown(event) {
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    openModal(SearchModal)
  }
  if (event.key === 'Escape') {
    if (modal.value) closeModal()
    sidebarOpen.value = false
  }
}

onMounted(() => window.addEventListener('keydown', onKeydown))
onUnmounted(() => window.removeEventListener('keydown', onKeydown))
</script>

<template>
  <LoginScreen v-if="!state.online && !state.demo" :message="state.loginMessage" />
  <template v-else>
    <AppSidebar :open="sidebarOpen" @close="sidebarOpen = false" />
    <div class="sidebar-mask" :class="{ show: sidebarOpen }" @click="sidebarOpen = false" />
    <main class="main-shell">
      <AppTopbar @menu="sidebarOpen = true" />
      <div class="view" tabindex="-1">
        <router-view />
      </div>
    </main>
  </template>
  <ToastHost />
  <ModalHost />
</template>
