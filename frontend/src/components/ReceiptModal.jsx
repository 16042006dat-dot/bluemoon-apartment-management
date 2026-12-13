import { Button, Descriptions, Divider, Flex, Modal, Typography } from 'antd';
import { PrinterOutlined } from '@ant-design/icons';
import { formatDate, formatMoney } from '../utils/format';

function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

/**
 * Modal xem và in biên lai / hóa đơn điện tử cho hóa đơn đã có khoản nộp (US07).
 * Hỗ trợ đối tượng BillSummary của hệ thống hóa đơn theo đợt thu.
 */
function ReceiptModal({ bill, onClose }) {
  if (!bill) return null;

  const receiptCode = `BM-${String(bill.id).padStart(6, '0')}`;
  const apartmentCode = bill.apartmentCode || '';
  const ownerName = bill.ownerName || '—';
  const feeTypeName = bill.feeTypeName || '';
  const periodName = bill.feePeriodName || '';
  const printedDate = formatDate(new Date());

  const handlePrint = () => {
    const win = window.open('', '_blank', 'width=760,height=680');
    if (!win) return;
    win.document.write(`<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8" />
  <title>Biên lai ${escapeHtml(receiptCode)}</title>
  <style>
    body { font-family: Arial, sans-serif; padding: 32px; color: #222; }
    .header { text-align: center; margin-bottom: 24px; }
    .header h2 { margin: 4px 0; letter-spacing: 0.5px; }
    .meta { color: #555; font-size: 13px; }
    table { width: 100%; border-collapse: collapse; margin: 20px 0; }
    td { padding: 10px 12px; border: 1px solid #d9d9d9; font-size: 14px; }
    td.label { width: 38%; background: #fafafa; font-weight: bold; }
    .amount { font-size: 16px; font-weight: bold; color: #1677ff; }
    .sign { display: flex; justify-content: space-between; margin-top: 48px; text-align: center; }
    .sign div { width: 42%; }
    .sign p { margin: 4px 0; }
  </style>
</head>
<body>
  <div class="header">
    <div><strong>BAN QUẢN TRỊ CHUNG CƯ BLUEMOON</strong></div>
    <h2>BIÊN LAI THU PHÍ</h2>
    <div class="meta">Mã biên lai: ${escapeHtml(receiptCode)} &nbsp;|&nbsp; Ngày in: ${escapeHtml(printedDate)}</div>
  </div>
  <table>
    <tr><td class="label">Mã căn hộ</td><td>${escapeHtml(apartmentCode)}</td></tr>
    <tr><td class="label">Chủ hộ</td><td>${escapeHtml(ownerName)}</td></tr>
    <tr><td class="label">Khoản thu</td><td>${escapeHtml(feeTypeName)}</td></tr>
    <tr><td class="label">Đợt thu</td><td>${escapeHtml(periodName)}</td></tr>
    <tr><td class="label">Số tiền phải nộp</td><td>${bill.amountDue != null ? escapeHtml(formatMoney(bill.amountDue)) : 'Tự nguyện'}</td></tr>
    <tr><td class="label">Số tiền đã nộp</td><td class="amount">${escapeHtml(formatMoney(bill.amountPaid))}</td></tr>
    <tr><td class="label">Còn thiếu</td><td>${bill.amountDue != null ? escapeHtml(formatMoney(bill.remaining)) : '0 ₫'}</td></tr>
  </table>
  <div class="sign">
    <div><p><strong>Người nộp tiền</strong></p><p class="meta">(Ký, ghi rõ họ tên)</p></div>
    <div><p><strong>Ban quản trị / Kế toán</strong></p><p class="meta">(Ký, ghi rõ họ tên)</p></div>
  </div>
</body>
</html>`);
    win.document.close();
    win.focus();
    win.print();
  };

  return (
    <Modal
      title={`Biên lai thu phí — ${receiptCode}`}
      open={Boolean(bill)}
      onCancel={onClose}
      width={600}
      footer={[
        <Button key="close" onClick={onClose}>
          Đóng
        </Button>,
        <Button key="print" type="primary" icon={<PrinterOutlined />} onClick={handlePrint}>
          In biên lai
        </Button>,
      ]}
    >
      <Flex vertical align="center" style={{ marginBottom: 12 }}>
        <Typography.Text strong>BAN QUẢN TRỊ CHUNG CƯ BLUEMOON</Typography.Text>
        <Typography.Title level={4} style={{ margin: '4px 0' }}>
          BIÊN LAI THU PHÍ ĐIỆN TỬ
        </Typography.Title>
        <Typography.Text type="secondary">
          Mã phiếu: {receiptCode} | Ngày in: {printedDate}
        </Typography.Text>
      </Flex>

      <Divider style={{ margin: '12px 0' }} />

      <Descriptions bordered size="small" column={1}>
        <Descriptions.Item label="Mã căn hộ">{apartmentCode}</Descriptions.Item>
        <Descriptions.Item label="Chủ hộ">{ownerName}</Descriptions.Item>
        <Descriptions.Item label="Khoản thu">{feeTypeName}</Descriptions.Item>
        <Descriptions.Item label="Đợt thu">{periodName}</Descriptions.Item>
        <Descriptions.Item label="Số tiền phải nộp">
          {bill.amountDue != null ? formatMoney(bill.amountDue) : 'Tự nguyện'}
        </Descriptions.Item>
        <Descriptions.Item label="Số tiền đã nộp">
          <Typography.Text strong type="success">
            {formatMoney(bill.amountPaid)}
          </Typography.Text>
        </Descriptions.Item>
        <Descriptions.Item label="Còn thiếu">
          {bill.amountDue != null ? formatMoney(bill.remaining) : formatMoney(0)}
        </Descriptions.Item>
      </Descriptions>
    </Modal>
  );
}

export default ReceiptModal;
