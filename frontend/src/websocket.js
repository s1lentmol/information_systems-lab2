import SockJS from 'sockjs-client';
import { Client } from '@stomp/stompjs';

class WebSocketService {
  constructor() {
    this.client = null;
    this.connected = false;
    this.listeners = [];
    this.importListeners = [];
  }

  connect() {
    if (this.connected) return Promise.resolve();

    return new Promise((resolve, reject) => {
      this.client = new Client({
        webSocketFactory: () => new SockJS('http://localhost:8088/ws'),
        reconnectDelay: 5000,
        heartbeatIncoming: 4000,
        heartbeatOutgoing: 4000,
        onConnect: () => {
          this.connected = true;
          
          // Подписка на изменения персон
          this.client.subscribe('/topic/person-changes', () => {
            this.listeners.forEach(callback => callback());
          });
          
          // Подписка на обновления импорта
          this.client.subscribe('/topic/import-updates', () => {
            this.importListeners.forEach(callback => callback());
          });
          
          resolve();
        },
        onStompError: () => {
          this.connected = false;
          reject(new Error('WebSocket connection error'));
        },
        onDisconnect: () => {
          this.connected = false;
        }
      });

      this.client.activate();
    });
  }

  disconnect() {
    if (this.client) {
      this.client.deactivate();
      this.connected = false;
    }
  }

  addChangeListener(callback) {
    this.listeners.push(callback);
  }

  removeChangeListener(callback) {
    this.listeners = this.listeners.filter(cb => cb !== callback);
  }

  addImportListener(callback) {
    this.importListeners.push(callback);
  }

  removeImportListener(callback) {
    this.importListeners = this.importListeners.filter(cb => cb !== callback);
  }
}

export const wsService = new WebSocketService();

// Удобные функции для использования в компонентах
export const connectWebSocket = () => wsService.connect();
export const disconnectWebSocket = () => wsService.disconnect();
export const subscribeToPersonChanges = (callback) => {
  wsService.addChangeListener(callback);
  return () => wsService.removeChangeListener(callback);
};
export const subscribeToImportUpdates = (callback) => {
  wsService.addImportListener(callback);
  return () => wsService.removeImportListener(callback);
};
