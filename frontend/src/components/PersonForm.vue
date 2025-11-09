<template>
  <div>
    <div class="page-header">
      <h2>{{ isEdit ? 'Редактирование персоны' : 'Создание персоны' }}</h2>
      <router-link to="/persons" class="btn ghost">← Назад к списку</router-link>
    </div>

    <div v-if="errorMessage" class="alert error">
      <div v-if="errorDetails.length > 0">
        <strong>Ошибка валидации данных:</strong>
        <ul style="margin-top: 10px; margin-bottom: 0;">
          <li v-for="(detail, index) in errorDetails" :key="index">{{ detail }}</li>
        </ul>
      </div>
      <div v-else>{{ errorMessage }}</div>
    </div>

    <div class="card">
      <form @submit.prevent="submitForm" class="form">
        <fieldset>
          <legend>Основная информация</legend>
          <div class="form-grid">
            <div class="field">
              <label>Имя *</label>
              <input v-model="form.name" required placeholder="Введите имя" />
            </div>
            
            <div class="field">
              <label>Email</label>
              <input v-model="form.email" type="email" placeholder="Введите email (необязательно)" />
            </div>
            
            <div class="field">
              <label>Рост *</label>
              <input v-model.number="form.height" type="number" step="0.01" required placeholder="Введите рост" />
            </div>
            
            <div class="field">
              <label>Дата рождения</label>
              <input v-model="form.birthday" type="date" />
            </div>
            
            <div class="field">
              <label>Цвет глаз</label>
              <select v-model="form.eyeColor">
                <option value="">Не указано</option>
                <option v-for="color in colors" :key="color" :value="color">{{ color }}</option>
              </select>
            </div>
            
            <div class="field">
              <label>Цвет волос</label>
              <select v-model="form.hairColor">
                <option value="">Не указано</option>
                <option v-for="color in colors" :key="color" :value="color">{{ color }}</option>
              </select>
            </div>
            
            <div class="field">
              <label>Национальность *</label>
              <select v-model="form.nationality" required>
                <option value="">Выберите</option>
                <option v-for="country in countries" :key="country" :value="country">{{ country }}</option>
              </select>
            </div>
          </div>
        </fieldset>

        <fieldset>
          <legend>Координаты</legend>
          <div class="form-grid">
            <div class="field">
              <label>X *</label>
              <input v-model.number="form.coordinates.x" type="number" required placeholder="Координата X" />
            </div>
            <div class="field">
              <label>Y *</label>
              <input v-model.number="form.coordinates.y" type="number" step="0.01" required placeholder="Координата Y" />
            </div>
          </div>
        </fieldset>

        <fieldset>
          <legend>Локация (необязательно)</legend>
          <div class="form-grid">
            <div class="field">
              <label>X</label>
              <input v-model.number="form.location.x" type="number" step="0.01" placeholder="Координата X локации" />
            </div>
            <div class="field">
              <label>Y</label>
              <input v-model.number="form.location.y" type="number" step="0.01" placeholder="Координата Y локации" />
            </div>
            <div class="field">
              <label>Z</label>
              <input v-model.number="form.location.z" type="number" step="0.01" placeholder="Координата Z локации" />
            </div>
          </div>
        </fieldset>

        <div class="form-actions">
          <button type="submit" class="btn" :disabled="loading">
            {{ loading ? 'Сохранение...' : 'Сохранить' }}
          </button>
          <router-link to="/persons" class="btn ghost">Отмена</router-link>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { personsApi } from '../api';
import { useReferenceData } from '../composables/useReferenceData';

const route = useRoute();
const router = useRouter();
const { colors, countries } = useReferenceData();

const isEdit = ref(false);
const loading = ref(false);
const errorMessage = ref('');
const errorDetails = ref([]);

const form = reactive({
  name: '',
  email: '',
  height: null,
  birthday: '',
  eyeColor: '',
  hairColor: '',
  nationality: '',
  coordinates: { x: null, y: null },
  location: { x: null, y: null, z: null }
});

const loadPerson = async (id) => {
  loading.value = true;
  try {
    const response = await personsApi.getOne(id);
    const person = response.data;
    
    Object.assign(form, {
      name: person.name,
      email: person.email || '',
      height: person.height,
      birthday: person.birthday?.substring(0, 10) || '',
      eyeColor: person.eyeColor || '',
      hairColor: person.hairColor || '',
      nationality: person.nationality,
      coordinates: { x: person.coordinates?.x || null, y: person.coordinates?.y || null },
      location: person.location 
        ? { x: person.location.x, y: person.location.y, z: person.location.z }
        : { x: null, y: null, z: null }
    });
  } catch (error) {
    errorMessage.value = 'Ошибка загрузки данных';
  } finally {
    loading.value = false;
  }
};

const submitForm = async () => {
  loading.value = true;
  errorMessage.value = '';
  errorDetails.value = [];
  
  try {
    const data = {
      name: form.name,
      email: form.email || null,
      height: form.height,
      birthday: form.birthday || null,
      eyeColor: form.eyeColor || null,
      hairColor: form.hairColor || null,
      nationality: form.nationality,
      coordinates: { x: form.coordinates.x, y: form.coordinates.y },
      location: (form.location.x !== null && form.location.x !== '') 
        ? { x: form.location.x, y: form.location.y || 0, z: form.location.z || 0 }
        : null
    };
    
    if (isEdit.value) {
      await personsApi.update(route.params.id, data);
    } else {
      await personsApi.create(data);
    }
    
    router.push('/persons');
  } catch (error) {
    console.error('Ошибка сохранения:', error);
    
    if (error.response?.data) {
      const errorData = error.response.data;
      if (errorData.errors && Array.isArray(errorData.errors)) {
        errorMessage.value = errorData.message || 'Ошибка валидации';
        errorDetails.value = errorData.errors;
      } else {
        errorMessage.value = errorData.message || errorData.error || 'Ошибка при сохранении';
      }
    } else {
      errorMessage.value = 'Ошибка при сохранении';
    }
  } finally {
    loading.value = false;
  }
};

onMounted(async () => {
  const id = route.params.id;
  if (id) {
    isEdit.value = true;
    await loadPerson(id);
  }
});
</script>
