import { formatDate, formatMoney } from './utils/format';

test('định dạng tiền VND', () => {
  expect(formatMoney(1500000).replace(/\s/g, ' ')).toBe('1.500.000 ₫');
});

test('định dạng ngày dd/MM/yyyy', () => {
  expect(formatDate('2026-12-01')).toBe('01/12/2026');
});
