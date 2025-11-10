<template>
  <div>
    <div class="page-header">
      <h2>Список персон</h2>
      <router-link to="/persons/new" class="btn">+ Создать</router-link>
    </div>

    <div v-if="message" :class="['alert', messageType]">
      {{ message }}
    </div>

    <div class="card">
      <h3>Фильтры и сортировка</h3>
      <div class="form-grid">
        <div class="field">
          <label>Поле для фильтрации</label>
          <select v-model="filterField" @change="onFilterFieldChange">
            <option value="">Без фильтра</option>
            <option value="name">Имя</option>
            <option value="eyeColor">Цвет глаз</option>
            <option value="hairColor">Цвет волос</option>
            <option value="nationality">Национальность</option>
          </select>
        </div>
        
        <div class="field" v-if="filterField">
          <label>Значение</label>
          <select v-if="isEnumField(filterField)" v-model="filterValue" @change="applyFilters">
            <option value="">Выберите значение</option>
            <option v-for="val in getEnumValues(filterField)" :key="val" :value="val">
              {{ val }}
            </option>
          </select>
          <input v-else v-model="filterValue" @input="applyFilters" placeholder="Введите значение" />
        </div>
        
        <div class="field">
          <label>Сортировка</label>
          <select v-model="sortField" @change="applyFilters">
            <option value="id">ID</option>
            <option value="name">Имя</option>
            <option value="height">Рост</option>
            <option value="creationDate">Дата создания</option>
          </select>
        </div>
        
        <div class="field">
          <label>Направление</label>
          <select v-model="sortDir" @change="applyFilters">
            <option value="asc">По возрастанию</option>
            <option value="desc">По убыванию</option>
          </select>
        </div>
      </div>
    </div>

    <div class="card">
      <div v-if="loading">Загрузка...</div>
      <div v-else-if="persons.length === 0">Нет данных</div>
      <table v-else>
        <thead>
          <tr>
            <th>ID</th>
            <th>Имя</th>
            <th>Email</th>
            <th>Рост</th>
            <th>Цвет волос</th>
            <th>Национальность</th>
            <th>Дата создания</th>
            <th>Действия</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="person in persons" :key="person.id">
            <td>{{ person.id }}</td>
            <td>{{ person.name }}</td>
            <td>{{ person.email || '—' }}</td>
            <td>{{ person.height }}</td>
            <td>{{ person.hairColor }}</td>
            <td>{{ person.nationality }}</td>
            <td>{{ formatDate(person.creationDate) }}</td>
            <td>
              <div class="actions">
                <router-link :to="`/persons/${person.id}`" class="btn ghost">Просмотр</router-link>
                <router-link :to="`/persons/${person.id}/edit`" class="btn ghost">Редактировать</router-link>
                <button @click="deletePerson(person.id)" class="btn danger">Удалить</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>

      <div class="pager">
        <button @click="prevPage" :disabled="page === 0" class="btn ghost">← Предыдущая</button>
        <span>Страница {{ page + 1 }} из {{ totalPages }}</span>
        <button @click="nextPage" :disabled="page >= totalPages - 1" class="btn ghost">Следующая →</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue';
import { personsApi } from '../api';
import { wsService } from '../websocket';
import { useNotification } from '../composables/useNotification';
import { useReferenceData } from '../composables/useReferenceData';

const persons = ref([]);
const loading = ref(false);
const page = ref(0);
const size = ref(10);
const totalPages = ref(0);
const filterField = ref('');
const filterValue = ref('');
const sortField = ref('id');
const sortDir = ref('asc');

const { message, messageType, showMessage } = useNotification();
const { colors, countries } = useReferenceData();

const isEnumField = (field) => ['eyeColor', 'hairColor', 'nationality'].includes(field);

const getEnumValues = (field) => {
  if (field === 'eyeColor' || field === 'hairColor') return colors;
  if (field === 'nationality') return countries;
  return [];
};

const onFilterFieldChange = () => {
  filterValue.value = '';
  if (!filterField.value) applyFilters();
};

const loadPersons = async () => {
  loading.value = true;
  try {
    const params = {
      page: page.value,
      size: size.value,
      sort: sortField.value,
      dir: sortDir.value
    };
    
    if (filterField.value && filterValue.value) {
      params.filterField = filterField.value;
      params.filterValue = filterValue.value;
    }

    const response = await personsApi.getAll(params);
    persons.value = response.data.content;
    totalPages.value = response.data.totalPages;
  } catch (error) {
    showMessage('Ошибка загрузки данных', 'error');
  } finally {
    loading.value = false;
  }
};

const deletePerson = async (id) => {
  if (!confirm('Вы уверены, что хотите удалить эту персону?')) return;
  
  try {
    await personsApi.delete(id);
    showMessage('Персона успешно удалена', 'success');
    loadPersons();
  } catch (error) {
    showMessage('Ошибка при удалении', 'error');
  }
};

const applyFilters = () => {
  page.value = 0;
  loadPersons();
};

const prevPage = () => {
  if (page.value > 0) {
    page.value--;
    loadPersons();
  }
};

const nextPage = () => {
  if (page.value < totalPages.value - 1) {
    page.value++;
    loadPersons();
  }
};

const formatDate = (date) => date ? new Date(date).toLocaleDateString('ru-RU') : '';

let handlePersonChange;

onMounted(() => {
  loadPersons();
  handlePersonChange = () => {
    console.log('Получено уведомление об изменении, обновляем список...');
    loadPersons();
  };
  wsService.addChangeListener(handlePersonChange);
});

onBeforeUnmount(() => {
  if (handlePersonChange) {
    wsService.removeChangeListener(handlePersonChange);
  }
});
</script>
