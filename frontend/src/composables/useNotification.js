import { ref } from 'vue';

export function useNotification() {
  const message = ref('');
  const messageType = ref('success');

  const showMessage = (text, type = 'success', duration = 3000) => {
    message.value = text;
    messageType.value = type;
    setTimeout(() => {
      message.value = '';
    }, duration);
  };

  const showSuccess = (text, duration = 3000) => {
    showMessage(text, 'success', duration);
  };

  const showError = (text, duration = 5000) => {
    showMessage(text, 'error', duration);
  };

  return {
    message,
    messageType,
    showMessage,
    showSuccess,
    showError
  };
}
