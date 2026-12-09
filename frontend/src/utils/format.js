import dayjs from 'dayjs';

const vnd = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 });

/** 1500000 -> "1.500.000 ₫" */
export const formatMoney = (value) => vnd.format(Number(value || 0));

/** "2026-12-09T10:30:00" -> "09/12/2026 10:30" */
export const formatDateTime = (value) => (value ? dayjs(value).format('DD/MM/YYYY HH:mm') : '');

/** "2026-12-01" -> "01/12/2026" */
export const formatDate = (value) => (value ? dayjs(value).format('DD/MM/YYYY') : '');
