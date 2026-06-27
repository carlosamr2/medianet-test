export const environment = {
  production: false,
  // Prefijos servidos por nginx en docker-compose (ver nginx.conf).
  // En dev local (ng serve) sin proxy, sustituye por las URLs absolutas.
  clienteApi: '/api/cliente',
  cuentaApi: '/api/cuenta'
};
