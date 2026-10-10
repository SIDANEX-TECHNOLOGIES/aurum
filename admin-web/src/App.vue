<template>
  <router-view />
</template>

<script setup>
import { onMounted } from 'vue'
import { useTenantStore } from './stores/tenant'

const tenantStore = useTenantStore()

onMounted(() => {
  tenantStore.fetchTenants()
})
</script>
