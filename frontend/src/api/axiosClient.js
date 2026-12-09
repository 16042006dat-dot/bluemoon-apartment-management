import axios from 'axios';

/**
 * Axios dùng chung để gọi Backend Spring Boot (port 8080).
 * Có thể đổi địa chỉ bằng biến môi trường REACT_APP_API_URL trong file .env
 */
const axiosClient = axios.create({
  baseURL: process.env.REACT_APP_API_URL || 'http://localhost:8080/api',
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

// Request: chỗ để đính kèm JWT Token ở giai đoạn 5
axiosClient.interceptors.request.use((config) => config);

// Response: trả thẳng phần data; khi lỗi thì gom thông báo dễ đọc vào error.message
axiosClient.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const data = error.response?.data;
    const message =
      data?.message ||
      data?.error ||
      (error.request && !error.response
        ? 'Không kết nối được tới máy chủ. Kiểm tra Backend đã chạy chưa?'
        : error.message);
    return Promise.reject(new Error(message));
  }
);

export default axiosClient;
