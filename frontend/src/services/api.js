import axios from 'axios';

const API_BASE_URL = 'http://localhost:8080/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Auth API
export const authAPI = {
  login: (username, password) => 
    api.post('/auth/login', { username, password }),
};

// Products API
export const productsAPI = {
  getAll: () => api.get('/products'),
  getById: (id) => api.get(`/products/${id}`),
  create: (product) => api.post('/products', product),
  update: (id, product) => api.put(`/products/${id}`, product),
  delete: (id) => api.delete(`/products/${id}`),
};

// Orders API
export const ordersAPI = {
  getAll: (userId) => api.get(`/orders${userId ? `?userId=${userId}` : ''}`),
  getById: (id) => api.get(`/orders/${id}`),
  create: (productId, quantity) => {
    const idempotencyKey = `order-${Date.now()}-${Math.random()}`;
    return api.post('/orders', 
      { productId, quantity },
      { headers: { 'Idempotency-Key': idempotencyKey } }
    );
  },
  cancel: (id) => api.post(`/orders/${id}/cancel`),
};

// Warehouses API
export const warehousesAPI = {
  getAll: () => api.get('/warehouses'),
  getById: (id) => api.get(`/warehouses/${id}`),
  create: (warehouse) => api.post('/warehouses', warehouse),
  update: (id, warehouse) => api.put(`/warehouses/${id}`, warehouse),
  delete: (id) => api.delete(`/warehouses/${id}`),
  getAllStocks: () => api.get('/warehouses/stocks'),
  getWarehouseStocks: (id) => api.get(`/warehouses/${id}/stocks`),
};

export default api;




