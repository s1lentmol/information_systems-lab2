import axios from 'axios';

const api = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' }
});

const createCrudApi = (resource) => ({
  getAll: (params) => api.get(`/${resource}`, { params }),
  getOne: (id) => api.get(`/${resource}/${id}`),
  create: (data) => api.post(`/${resource}`, data),
  update: (id, data) => api.put(`/${resource}/${id}`, data),
  delete: (id) => api.delete(`/${resource}/${id}`),
  getReferenceData: () => api.get(`/${resource}/reference-data`)
});

export const personsApi = createCrudApi('persons');

export const opsApi = {
  deleteByNationality: (nationality) => 
    api.delete('/ops/delete-by-nationality', { params: { nationality } }),
  getHeightGreater: (height) => 
    api.get('/ops/height-greater', { params: { height } }),
  getUniqueHeights: () => 
    api.get('/ops/unique-heights'),
  getHairShare: (hairColor) => 
    api.get('/ops/hair-share', { params: { hairColor } }),
  getHairCountInLocation: (hairColor, locationId) => 
    api.get('/ops/hair-count-in-location', { params: { hairColor, locationId } })
};

export const importApi = {
  importPersons: async (formData) => {
    const response = await api.post('/import/persons', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    });
    return response.data;
  },
  getImportHistory: async () => {
    const response = await api.get('/import/history');
    return response.data;
  },
  getImportHistoryById: async (id) => {
    const response = await api.get(`/import/history/${id}`);
    return response.data;
  }
};

export { api };
export default {
  ...personsApi,
  importPersons: importApi.importPersons,
  getImportHistory: importApi.getImportHistory,
  getImportHistoryById: importApi.getImportHistoryById
};
