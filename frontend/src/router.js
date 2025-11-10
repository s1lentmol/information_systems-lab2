import { createRouter, createWebHistory } from 'vue-router';
import PersonsList from './components/PersonsList.vue';
import PersonForm from './components/PersonForm.vue';
import PersonView from './components/PersonView.vue';
import OpsPage from './components/OpsPage.vue';
import ImportPage from './components/ImportPage.vue';

const routes = [
  {
    path: '/',
    redirect: '/persons'
  },
  {
    path: '/persons',
    name: 'PersonsList',
    component: PersonsList
  },
  {
    path: '/persons/new',
    name: 'PersonCreate',
    component: PersonForm
  },
  {
    path: '/persons/:id',
    name: 'PersonView',
    component: PersonView
  },
  {
    path: '/persons/:id/edit',
    name: 'PersonEdit',
    component: PersonForm
  },
  {
    path: '/ops',
    name: 'Operations',
    component: OpsPage
  },
  {
    path: '/import',
    name: 'Import',
    component: ImportPage
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

export default router;
