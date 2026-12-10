/**
 * Centralized frontend configuration for PSYRA.
 * Keeps the backend API base URL in one place for independent frontend/backend hosting.
 */
(function () {
  const host = window.location.hostname === '127.0.0.1' ? '127.0.0.1' : 'localhost';
  const defaultApiBase = `http://${host}:8080`;

  window.PSYRA_CONFIG = {
    API_BASE_URL: window.PSYRA_API_BASE_URL || defaultApiBase
  };
})();
