import { formatDate, formatMoney, formatNumberInput, parseNumberInput } from './utils/format';

test('định dạng tiền VND', () => {
  expect(formatMoney(1500000).replace(/\s/g, ' ')).toBe('1.500.000 ₫');
});

test('định dạng ngày dd/MM/yyyy', () => {
  expect(formatDate('2026-12-01')).toBe('01/12/2026');
});

test('ô nhập tiền: định dạng rồi đọc lại không đổi giá trị', () => {
  expect(formatNumberInput(1200000)).toBe('1.200.000');
  expect(formatNumberInput('318500.5')).toBe('318.500,5');
  expect(parseNumberInput('1.200.000')).toBe('1200000');
  expect(parseNumberInput('318.500,5')).toBe('318500.5');
  expect(formatNumberInput(undefined)).toBe('');
});
