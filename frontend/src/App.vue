<template>
  <div>
    <nav class="nav">
      <div class="nav-inner">
        <router-link to="/persons">Список персон</router-link>
        <router-link to="/persons/new">Создать персону</router-link>
        <router-link to="/import">Импорт</router-link>
        <router-link to="/ops">Операции</router-link>
      </div>
    </nav>

    <!-- Основной контент -->
    <div class="container">
      <router-view />
    </div>
  </div>
</template>

<script>
import { wsService } from './websocket';

export default {
  name: 'App',
  mounted() {
    // Подключаемся к WebSocket при запуске приложения
    wsService.connect().catch(error => {
      console.error('Не удалось подключиться к WebSocket:', error);
    });
  },
  beforeUnmount() {
    // Отключаемся от WebSocket при закрытии приложения
    wsService.disconnect();
  }
}
</script>
