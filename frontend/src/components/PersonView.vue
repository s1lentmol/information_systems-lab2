<template>
  <div>
    <div class="page-header">
      <h2>Просмотр персоны</h2>
      <div class="actions">
        <router-link :to="`/persons/${$route.params.id}/edit`" class="btn">Редактировать</router-link>
        <router-link to="/persons" class="btn ghost">← К списку</router-link>
      </div>
    </div>

    <div v-if="loading" class="card">Загрузка...</div>
    <div v-else-if="errorMessage" class="alert error">{{ errorMessage }}</div>
    <div v-else-if="person" class="card">
      <!-- Основная информация -->
      <h3>Основная информация</h3>
      <div class="details">
        <div>
          <dt>ID</dt>
          <dd>{{ person.id }}</dd>
        </div>
        <div>
          <dt>Имя</dt>
          <dd>{{ person.name }}</dd>
        </div>
        <div v-if="person.email">
          <dt>Email</dt>
          <dd>{{ person.email }}</dd>
        </div>
        <div>
          <dt>Рост</dt>
          <dd>{{ person.height }} см</dd>
        </div>
        <div>
          <dt>Цвет глаз</dt>
          <dd>{{ person.eyeColor || 'Не указан' }}</dd>
        </div>
        <div>
          <dt>Цвет волос</dt>
          <dd>{{ person.hairColor || 'Не указан' }}</dd>
        </div>
        <div>
          <dt>Национальность</dt>
          <dd>{{ person.nationality }}</dd>
        </div>
        <div>
          <dt>Дата создания</dt>
          <dd>{{ formatDate(person.creationDate) }}</dd>
        </div>
      </div>

      <!-- Координаты -->
      <h3>Координаты</h3>
      <div v-if="person.coordinates" class="details">
        <div>
          <dt>X</dt>
          <dd>{{ person.coordinates.x }}</dd>
        </div>
        <div>
          <dt>Y</dt>
          <dd>{{ person.coordinates.y }}</dd>
        </div>
      </div>

      <!-- Локация -->
      <h3>Локация</h3>
      <div v-if="person.location" class="details">
        <div>
          <dt>X</dt>
          <dd>{{ person.location.x }}</dd>
        </div>
        <div>
          <dt>Y</dt>
          <dd>{{ person.location.y }}</dd>
        </div>
        <div>
          <dt>Z</dt>
          <dd>{{ person.location.z }}</dd>
        </div>
        <div v-if="person.location.name">
          <dt>Название</dt>
          <dd>{{ person.location.name }}</dd>
        </div>
      </div>
      <div v-else class="details">
        <p>Локация не указана</p>
      </div>

      <!-- Действия -->
      <div class="form-actions" style="margin-top: 24px;">
        <button @click="deletePerson" class="btn danger">Удалить</button>
        <router-link to="/persons" class="btn ghost">Назад</router-link>
      </div>
    </div>
  </div>
</template>

<script>
import { personsApi } from '../api';
import { wsService } from '../websocket';

export default {
  name: 'PersonView',
  data() {
    return {
      person: null,
      loading: false,
      errorMessage: ''
    };
  },
  mounted() {
    this.loadPerson();
    
    // Подписываемся на изменения через WebSocket
    this.handlePersonChange = () => {
      console.log('Получено уведомление об изменении, обновляем персону...');
      this.loadPerson();
    };
    wsService.addChangeListener(this.handlePersonChange);
  },
  beforeUnmount() {
    // Отписываемся от изменений
    if (this.handlePersonChange) {
      wsService.removeChangeListener(this.handlePersonChange);
    }
  },
  methods: {
    // Загрузка данных персоны
    async loadPerson() {
      this.loading = true;
      try {
        const response = await personsApi.getOne(this.$route.params.id);
        this.person = response.data;
      } catch (error) {
        this.errorMessage = 'Ошибка загрузки данных';
      } finally {
        this.loading = false;
      }
    },
    
    // Удаление персоны
    async deletePerson() {
      if (!confirm('Вы уверены, что хотите удалить эту персону?')) {
        return;
      }
      
      try {
        await personsApi.delete(this.$route.params.id);
        this.$router.push('/persons');
      } catch (error) {
        this.errorMessage = 'Ошибка при удалении';
      }
    },
    
    // Форматирование даты
    formatDate(date) {
      if (!date) return '';
      return new Date(date).toLocaleString('ru-RU');
    }
  }
};
</script>
