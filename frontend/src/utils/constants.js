import { Tag } from 'antd';

/** Nhãn tiếng Việt + màu của các giá trị enum từ Backend. */
export const ROLES = {
  ADMIN: { label: 'Quản trị viên', color: 'blue' },
  ACCOUNTANT: { label: 'Kế toán', color: 'gold' },
  USER: { label: 'Cư dân', color: 'green' },
};

export const APARTMENT_STATUS = {
  EMPTY: { label: 'Trống', color: 'default' },
  OCCUPIED: { label: 'Đang ở', color: 'green' },
};

export const RESIDENT_STATUS = {
  RESIDENT: { label: 'Thường trú', color: 'green' },
  TEMP_RESIDENT: { label: 'Tạm trú', color: 'blue' },
  TEMP_AWAY: { label: 'Tạm vắng', color: 'orange' },
};

export const VEHICLE_TYPES = {
  MOTORBIKE: { label: 'Xe máy', color: 'blue' },
  CAR: { label: 'Ô tô', color: 'purple' },
};

export const CALCULATION_METHODS = {
  PER_M2: { label: 'Theo m²', color: 'blue' },
  FIXED: { label: 'Cố định', color: 'cyan' },
  UTILITY: { label: 'Thu hộ (Điện/Nước/Internet)', color: 'purple' },
  VOLUNTARY: { label: 'Tự nguyện', color: 'default' },
};

export const PERIOD_STATUS = {
  UPCOMING: { label: 'Sắp thu', color: 'default' },
  OPEN: { label: 'Đang thu', color: 'green' },
  ENDED: { label: 'Đã kết thúc', color: 'orange' },
};

export const BILL_STATUS = {
  UNPAID: { label: 'Chưa đóng', color: 'red' },
  PARTIAL: { label: 'Đóng một phần', color: 'orange' },
  PAID: { label: 'Đã đóng', color: 'green' },
};

/** Đổi bảng nhãn ở trên thành options cho <Select>. */
export const toOptions = (map) => Object.entries(map).map(([value, { label }]) => ({ value, label }));

/** Hàm render cột của <Table>: hiện <Tag> theo bảng nhãn. */
export const renderTag = (map) => (value) =>
  value ? <Tag color={map[value]?.color}>{map[value]?.label || value}</Tag> : '-';

/** Quy tắc mật khẩu, giống @StrongPassword ở Backend. */
export const PASSWORD_RULES = [
  { required: true, message: 'Nhập mật khẩu' },
  { pattern: /^(?=.*\p{L})(?=.*\d).{8,}$/u, message: 'Mật khẩu tối thiểu 8 ký tự, gồm cả chữ và số' },
];

/** Quy tắc ô "Nhập lại mật khẩu": phải khớp với ô có tên field. */
export const confirmPasswordRules = (field) => [
  { required: true, message: 'Nhập lại mật khẩu' },
  ({ getFieldValue }) => ({
    validator: (_, value) =>
      !value || value === getFieldValue(field)
        ? Promise.resolve()
        : Promise.reject(new Error('Mật khẩu nhập lại không khớp')),
  }),
];
