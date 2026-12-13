import axios from 'axios';

/** Khóa lưu Token và thông tin tài khoản trong localStorage. */
export const TOKEN_KEY = 'bluemoon_token';
export const USER_KEY = 'bluemoon_user';

/** Sự kiện phát ra khi Token hết hạn / không hợp lệ, AuthContext sẽ đăng xuất. */
export const UNAUTHORIZED_EVENT = 'bluemoon:unauthorized';

/**
 * Axios dùng chung để gọi Backend Spring Boot (port 8080).
 * Có thể đổi địa chỉ bằng biến môi trường REACT_APP_API_URL trong file frontend/.env
 */
export const API_BASE_URL = process.env.REACT_APP_API_URL || 'http://localhost:8080/api';
export const API_ORIGIN = API_BASE_URL.replace(/\/api\/?$/, '');

/** Ghép đường dẫn ảnh tương đối (/images/...) với địa chỉ Backend để hiển thị trên trình duyệt. */
export const resolveImageUrl = (path) => {
  if (!path) return undefined;
  if (/^(https?:|data:|blob:)/i.test(path)) return path;
  return `${API_ORIGIN}${path.startsWith('/') ? '' : '/'}${path}`;
};

const axiosClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

// Request: tự động đính kèm "Authorization: Bearer <token>" nếu đã đăng nhập
axiosClient.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  if (config.data instanceof FormData) {
    delete config.headers['Content-Type'];
  }
  return config;
});

// Response: trả thẳng phần data; khi lỗi thì gom thông báo dễ đọc vào error.message
axiosClient.interceptors.response.use(
  (response) => response.data,
  async (error) => {
    const status = error.response?.status;
    let data = error.response?.data;

    // Request tải file (responseType blob): lỗi JSON cũng bị trả về dạng Blob -> đọc lại thành object
    if (data instanceof Blob) {
      try {
        data = JSON.parse(await data.text());
      } catch {
        data = null;
      }
    }

    // Token hết hạn / sai -> báo cho AuthContext đăng xuất (trừ chính request đăng nhập)
    if (status === 401 && !error.config?.url?.includes('/auth/login')) {
      window.dispatchEvent(new Event(UNAUTHORIZED_EVENT));
    }

    const message =
      data?.message ||
      data?.error ||
      (error.request && !error.response
        ? 'Không kết nối được tới máy chủ. Kiểm tra Backend đã chạy chưa?'
        : error.message);
    const wrapped = new Error(message);
    wrapped.status = status;
    throw wrapped;
  }
);

export default axiosClient;
