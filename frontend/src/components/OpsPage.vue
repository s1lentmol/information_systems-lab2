<template>
  <div>
    <div class="page-header">
      <h2>Операции</h2>
    </div>

    <div v-if="message" :class="['alert', messageType]">
      {{ message }}
    </div>

    <div class="ops-grid">
      <div class="ops-card">
        <h3>Удалить по национальности</h3>
        <p class="muted">Удаляет все записи с указанной национальностью</p>
        
        <div class="field">
          <label>Национальность</label>
          <select v-model="deleteNationality">
            <option value="">Выберите</option>
            <option v-for="country in countries" :key="country" :value="country">
              {{ country }}
            </option>
          </select>
        </div>
        
        <button @click="performDeleteByNationality" class="btn danger" :disabled="!deleteNationality">
          Удалить
        </button>
      </div>

      <div class="ops-card">
        <h3>Рост больше чем</h3>
        <p class="muted">Показывает персон с ростом больше указанного</p>
        
        <div class="field">
          <label>Минимальный рост</label>
          <input v-model.number="minHeight" type="number" placeholder="Введите рост" />
        </div>
        
        <button @click="performHeightGreater" class="btn" :disabled="!minHeight">
          Найти
        </button>
        
        <div v-if="heightResults.length > 0">
          <h4>Найдено: {{ heightResults.length }}</h4>
          <ul class="list-chips">
            <li v-for="person in heightResults" :key="person.id">
              {{ person.name }} ({{ person.height }} см)
            </li>
          </ul>
        </div>
      </div>

      <div class="ops-card">
        <h3>Уникальные значения роста</h3>
        <p class="muted">Показывает все уникальные значения роста</p>
        
        <button @click="performUniqueHeights" class="btn">
          Показать
        </button>
        
        <div v-if="uniqueHeights.length > 0">
          <h4>Найдено: {{ uniqueHeights.length }}</h4>
          <ul class="list-chips">
            <li v-for="height in uniqueHeights" :key="height">
              {{ height }} см
            </li>
          </ul>
        </div>
      </div>

      <div class="ops-card">
        <h3>Процент по цвету волос</h3>
        <p class="muted">Показывает процент людей с указанным цветом волос</p>
        
        <div class="field">
          <label>Цвет волос</label>
          <select v-model="hairColorForShare">
            <option value="">Выберите</option>
            <option v-for="color in colors" :key="color" :value="color">
              {{ color }}
            </option>
          </select>
        </div>
        
        <button @click="performHairShare" class="btn" :disabled="!hairColorForShare">
          Вычислить
        </button>
        
        <div v-if="hairShareResult !== null">
          <h4>Результат: {{ hairShareResult }}%</h4>
        </div>
      </div>

      <div class="ops-card">
        <h3>Подсчет в локации</h3>
        <p class="muted">Считает людей с определенным цветом волос в локации</p>
        
        <div class="field">
          <label>Цвет волос</label>
          <select v-model="hairColorForCount">
            <option value="">Выберите</option>
            <option v-for="color in colors" :key="color" :value="color">
              {{ color }}
            </option>
          </select>
        </div>
        
        <div class="field">
          <label>ID локации</label>
          <input v-model.number="locationId" type="number" placeholder="Введите ID" />
        </div>
        
        <button @click="performHairCountInLocation" class="btn" :disabled="!hairColorForCount || !locationId">
          Подсчитать
        </button>
        
        <div v-if="hairCountResult !== null">
          <h4>Результат: {{ hairCountResult }} человек</h4>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue';
import { opsApi } from '../api';
import { useNotification } from '../composables/useNotification';
import { useReferenceData } from '../composables/useReferenceData';

const { message, messageType, showMessage } = useNotification();
const { colors, countries } = useReferenceData();

const deleteNationality = ref('');
const minHeight = ref(null);
const hairColorForShare = ref('');
const hairColorForCount = ref('');
const locationId = ref(null);

const heightResults = ref([]);
const uniqueHeights = ref([]);
const hairShareResult = ref(null);
const hairCountResult = ref(null);

const performDeleteByNationality = async () => {
  if (!confirm(`Вы уверены, что хотите удалить все записи с национальностью ${deleteNationality.value}?`)) {
    return;
  }
  
  try {
    const response = await opsApi.deleteByNationality(deleteNationality.value);
    showMessage(`Удалено записей: ${response.data.deleted}`, 'success');
    deleteNationality.value = '';
  } catch (error) {
    showMessage('Ошибка при удалении', 'error');
  }
};

const performHeightGreater = async () => {
  try {
    const response = await opsApi.getHeightGreater(minHeight.value);
    heightResults.value = response.data;
    
    if (heightResults.value.length === 0) {
      showMessage('Ничего не найдено', 'error');
    }
  } catch (error) {
    showMessage('Ошибка при поиске', 'error');
  }
};

const performUniqueHeights = async () => {
  try {
    const response = await opsApi.getUniqueHeights();
    uniqueHeights.value = response.data;
    
    if (uniqueHeights.value.length === 0) {
      showMessage('Нет данных', 'error');
    }
  } catch (error) {
    showMessage('Ошибка при получении данных', 'error');
  }
};

const performHairShare = async () => {
  try {
    const response = await opsApi.getHairShare(hairColorForShare.value);
    hairShareResult.value = response.data.share.toFixed(2);
  } catch (error) {
    showMessage('Ошибка при вычислении', 'error');
  }
};

const performHairCountInLocation = async () => {
  try {
    const response = await opsApi.getHairCountInLocation(hairColorForCount.value, locationId.value);
    hairCountResult.value = response.data.count;
  } catch (error) {
    showMessage('Ошибка при подсчете', 'error');
  }
};
</script>
