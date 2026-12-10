import dayjs from 'dayjs';

const vnd = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 });

/** 1500000 -> "1.500.000 ₫" */
export const formatMoney = (value) => vnd.format(Number(value || 0));

/** "2026-12-09T10:30:00" -> "09/12/2026 10:30" */
export const formatDateTime = (value) => (value ? dayjs(value).format('DD/MM/YYYY HH:mm') : '');

/** "2026-12-01" -> "01/12/2026" */
export const formatDate = (value) => (value ? dayjs(value).format('DD/MM/YYYY') : '');

/** 318500.5 -> "318.500,5" (kiểu Việt Nam) */
export const formatNumberInput = (value) => {
  const [integer, decimal] = String(value ?? '').split('.');
  const grouped = integer.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
  return decimal === undefined ? grouped : `${grouped},${decimal}`;
};

/** "318.500,5" -> "318500.5" */
export const parseNumberInput = (text) => text.replace(/[^\d,]/g, '').replace(',', '.');

/** Props cho <InputNumber> nhập tiền: hiện dấu chấm ngăn cách hàng nghìn. */
export const moneyInputProps = {
  step: 1000,
  style: { width: '100%' },
  formatter: formatNumberInput,
  parser: parseNumberInput,
};
