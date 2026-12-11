import { App, Button, Descriptions, Flex, Modal, Typography } from 'antd';
import { Copy, QrCode } from 'lucide-react';
import { formatMoney } from '../utils/format';

/**
 * Modal thanh toán nhanh qua VietQR cho cư dân (RAW-007).
 * Tự điền sẵn số tiền còn thiếu và nội dung chuyển khoản theo mã căn hộ & đợt thu.
 */
function VietQrModal({ bill, onClose }) {
  const { message } = App.useApp();
  if (!bill) return null;

  const amount = Math.max(0, Math.round(Number(bill.remaining || bill.amountDue || 0)));
  const transferContent = `BM ${bill.apartmentCode || ''} ${bill.feePeriodName || ''}`.trim();
  const qrUrl = `https://img.vietqr.io/image/VCB-0011001932418-compact2.png?amount=${amount}&addInfo=${encodeURIComponent(
    transferContent
  )}&accountName=${encodeURIComponent('BAN QUAN TRI CHUNG CU BLUEMOON')}`;

  const copyContent = async () => {
    try {
      await navigator.clipboard.writeText(transferContent);
      message.success('Đã sao chép nội dung chuyển khoản');
    } catch {
      message.info(transferContent);
    }
  };

  return (
    <Modal
      title={
        <Flex align="center" gap={8}>
          <QrCode size={18} color="#B8860B" />
          <span>Thanh toán chuyển khoản VietQR</span>
        </Flex>
      }
      open={Boolean(bill)}
      onCancel={onClose}
      footer={
        <Button type="primary" onClick={onClose}>
          Đóng
        </Button>
      }
      width={520}
    >
      <Flex vertical align="center" gap={14}>
        <div
          style={{
            padding: 12,
            borderRadius: 16,
            background: '#FDF8EE',
            border: '1px solid rgba(212, 175, 55, 0.45)',
          }}
        >
          <img
            src={qrUrl}
            alt="Mã VietQR thanh toán BlueMoon"
            style={{ width: 250, height: 'auto', display: 'block', borderRadius: 10 }}
          />
        </div>

        <Typography.Text style={{ color: '#5C677D', fontSize: 13, textAlign: 'center' }}>
          Mở ứng dụng ngân hàng để quét mã QR. Sau khi chuyển khoản thành công, Ban quản trị / Kế toán sẽ xác nhận và
          cập nhật trạng thái hóa đơn.
        </Typography.Text>

        <Descriptions bordered size="small" column={1} style={{ width: '100%' }}>
          <Descriptions.Item label="Ngân hàng">Vietcombank (VCB)</Descriptions.Item>
          <Descriptions.Item label="Số tài khoản">0011001932418</Descriptions.Item>
          <Descriptions.Item label="Chủ tài khoản">BAN QUAN TRI CHUNG CU BLUEMOON</Descriptions.Item>
          <Descriptions.Item label="Số tiền thanh toán">
            <Typography.Text strong style={{ color: '#1D4ED8', fontSize: 15 }}>
              {amount > 0 ? formatMoney(amount) : 'Tùy tâm (khoản tự nguyện)'}
            </Typography.Text>
          </Descriptions.Item>
          <Descriptions.Item label="Nội dung chuyển khoản">
            <Flex justify="space-between" align="center" gap={8}>
              <Typography.Text code>{transferContent}</Typography.Text>
              <Button size="small" icon={<Copy size={13} />} onClick={copyContent}>
                Sao chép
              </Button>
            </Flex>
          </Descriptions.Item>
        </Descriptions>
      </Flex>
    </Modal>
  );
}

export default VietQrModal;
