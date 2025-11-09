<template>
  <div class="import-page">
    <h1>Импорт данных</h1>
    <div class="upload-section">
      <h2>Загрузка JSON файла</h2>
      <div class="upload-form">
        <input
          type="file"
          ref="fileInput"
          @change="selectFile"
          accept=".json"
          :disabled="uploading"
        />
        <button @click="upload" :disabled="!file || uploading" class="btn btn-primary">
          {{ uploading ? 'Загрузка...' : 'Импортировать' }}
        </button>
      </div>
      <div v-if="file" class="file-info">
        Выбран: <strong>{{ file.name }}</strong> ({{ fileSize(file.size) }})
      </div>
    </div>

    <!-- История импорта -->
    <div class="history-section">
      <div class="section-header">
        <h2>История импорта</h2>
        <button @click="loadHistory" class="btn btn-secondary" :disabled="loading">
          Обновить
        </button>
      </div>

      <div v-if="loading" class="loading">Загрузка...</div>
      <div v-else-if="history.length === 0" class="empty-state">
        История импорта пуста
      </div>

      <table v-else class="history-table">
        <thead>
          <tr>
            <th>ID</th>
            <th>Файл</th>
            <th>Статус</th>
            <th>Дата</th>
            <th>Время</th>
            <th>Объектов</th>
            <th>Воркеров</th>
            <th>Ошибка</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in history" :key="item.id" class="history-row">
            <td>{{ item.id }}</td>
            <td>{{ item.filename }}</td>
            <td>
              <span :class="['status-badge', statusClass(item.status)]">
                {{ statusText(item.status) }}
              </span>
            </td>
            <td>{{ formatDate(item.startTime) }}</td>
            <td>{{ formatTime(item.durationMs) }}</td>
            <td>{{ item.addedObjectsCount || '—' }}</td>
            <td>{{ item.workersUsed || '—' }}</td>
            <td class="error-cell" @click="toggleError(item.id)">
              <div v-if="item.errorMessage">
                <div v-if="expandedError !== item.id" class="error-preview">
                  {{ truncate(item.errorMessage, 50) }}
                </div>
                <div v-else class="error-full">
                  {{ item.errorMessage }}
                </div>
              </div>
              <span v-else>—</span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script>
import { ref, onMounted, onUnmounted } from 'vue';
import apiClient from '../api';
import { useNotification } from '../composables/useNotification';
import { connectWebSocket, disconnectWebSocket, subscribeToImportUpdates } from '../websocket';
import '../assets/import-page.css';

export default {
  name: 'ImportPage',
  setup() {
    const { showSuccess, showError } = useNotification();
    
    const fileInput = ref(null);
    const file = ref(null);
    const uploading = ref(false);
    const loading = ref(false);
    const history = ref([]);
    const expandedError = ref(null);
    
    let unsubscribe = null;

    // Выбор файла
    const selectFile = (e) => {
      file.value = e.target.files[0];
    };

    // Загрузка файла
    const upload = async () => {
      if (!file.value) return;

      uploading.value = true;
      const formData = new FormData();
      formData.append('file', file.value);

      try {
        await apiClient.importPersons(formData);
        showSuccess(`Импорт запущен: ${file.value.name}`);
        
        // Очистка
        file.value = null;
        if (fileInput.value) {
          fileInput.value.value = '';
        }

        await loadHistory();
      } catch (error) {
        showError(error.message || 'Ошибка загрузки файла');
      } finally {
        uploading.value = false;
      }
    };

    // Загрузка истории
    const loadHistory = async () => {
      loading.value = true;
      try {
        history.value = await apiClient.getImportHistory();
      } catch (error) {
        showError('Ошибка загрузки истории');
      } finally {
        loading.value = false;
      }
    };

    // Раскрыть/скрыть ошибку
    const toggleError = (id) => {
      expandedError.value = expandedError.value === id ? null : id;
    };

    // Форматирование статуса
    const statusText = (status) => {
      const map = {
        IN_PROGRESS: 'В процессе',
        SUCCESS: 'Успешно',
        FAILED: 'Ошибка'
      };
      return map[status] || status;
    };

    const statusClass = (status) => {
      return status.toLowerCase().replace('_', '-');
    };

    // Форматирование даты
    const formatDate = (dateTime) => {
      if (!dateTime) return '—';
      return new Date(dateTime).toLocaleString('ru-RU');
    };

    // Форматирование времени
    const formatTime = (ms) => {
      if (!ms) return '—';
      if (ms < 1000) return `${ms} мс`;
      const sec = Math.floor(ms / 1000);
      if (sec < 60) return `${sec} сек`;
      const min = Math.floor(sec / 60);
      return `${min} мин ${sec % 60} сек`;
    };

    // Форматирование размера файла
    const fileSize = (bytes) => {
      if (bytes < 1024) return `${bytes} B`;
      if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
      return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
    };

    // Обрезка текста
    const truncate = (text, len) => {
      if (!text || text.length <= len) return text;
      return text.substring(0, len) + '... (нажмите для полного текста)';
    };

    onMounted(async () => {
      await loadHistory();
      connectWebSocket();
      unsubscribe = subscribeToImportUpdates(loadHistory);
    });

    onUnmounted(() => {
      if (unsubscribe) unsubscribe();
      disconnectWebSocket();
    });

    return {
      fileInput,
      file,
      uploading,
      loading,
      history,
      expandedError,
      selectFile,
      upload,
      loadHistory,
      toggleError,
      statusText,
      statusClass,
      formatDate,
      formatTime,
      fileSize,
      truncate
    };
  }
};
</script>
