import { useEffect, useRef, useState } from 'react';
import { App, Button, Descriptions, Divider, Flex, Image, Input, Modal, Typography } from 'antd';
import { UploadOutlined } from '@ant-design/icons';
import { Copy, QrCode } from 'lucide-react';
import axiosClient from '../api/axiosClient';
import { formatDateTime, formatMoney } from '../utils/format';

/** Nén ảnh biên lai chuyển khoản về tối đa 900px (JPEG) để vẫn rõ nét chữ mà lưu nhẹ trong DB. */
function resizeReceiptImage(file, maxSize = 900) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Không đọc được file ảnh'));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('File chọn không phải hình ảnh hợp lệ'));
      img.onload = () => {
        const scale = Math.min(1, maxSize / Math.max(img.width, img.height));
        const width = Math.max(1, Math.round(img.width * scale));
        const height = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement('canvas');
        canvas.width = width;
        canvas.height = height;
        canvas.getContext('2d').drawImage(img, 0, 0, width, height);
        resolve(canvas.toDataURL('image/jpeg', 0.82));
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
}

/** Modal mã QR chuyển khoản (VietQR) kèm tải ảnh chứng từ chuyển khoản gửi Ban quản trị. */
function VietQrModal({ bill, onClose, onUploaded }) {
  const { message } = App.useApp();
  const fileInputRef = useRef(null);
  const [proofUrl, setProofUrl] = useState(null);
  const [note, setNote] = useState('');
  const [uploading, setUploading] = useState(false);

  useEffect(() => {
    setProofUrl(bill?.paymentProofUrl || null);
    setNote('');
  }, [bill]);

  if (!bill) return null;

  const amount = Math.max(0, Math.round(Number(bill.remaining || bill.amountDue || 0)));
  const transferContent = `BM ${bill.apartmentCode || ''} ${bill.feePeriodName || ''}`.trim();
  const qrUrl = '/vietqr-bluemoon.jpg';

  const copyContent = async () => {
    try {
      await navigator.clipboard.writeText(transferContent);
      message.success('Đã sao chép nội dung chuyển khoản');
    } catch {
      message.info(transferContent);
    }
  };

  const handleChooseFile = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    if (!file.type.startsWith('image/')) {
      message.error('Vui lòng chọn file ảnh chụp màn hình chuyển khoản');
      return;
    }
    try {
      const dataUrl = await resizeReceiptImage(file);
      setProofUrl(dataUrl);
    } catch (err) {
      message.error(err.message);
    }
  };

  const handleUploadProof = async () => {
    if (!proofUrl) {
      message.warning('Vui lòng chọn ảnh đã chuyển khoản trước khi gửi');
      return;
    }
    setUploading(true);
    try {
      await axiosClient.post(`/user/my-bills/${bill.id}/proof`, {
        proofImageUrl: proofUrl,
        note: note.trim() || undefined,
      });
      message.success('Đã gửi ảnh chứng từ chuyển khoản cho Ban quản trị');
      onUploaded?.();
      onClose();
    } catch (err) {
      message.error(err.message);
    } finally {
      setUploading(false);
    }
  };

  const hasNewImage = Boolean(proofUrl && proofUrl !== bill.paymentProofUrl);

  return (
    <Modal
      title={
        <Flex align="center" gap={8}>
          <QrCode size={18} color="#B8860B" />
          <span>Thanh toán VietQR & Gửi ảnh chuyển khoản</span>
        </Flex>
      }
      open={Boolean(bill)}
      onCancel={onClose}
      footer={
        <Flex justify="flex-end" gap={8}>
          <Button onClick={onClose}>Đóng</Button>
          <Button type="primary" loading={uploading} disabled={!proofUrl} onClick={handleUploadProof}>
            {bill.paymentProofUrl && !hasNewImage ? 'Gửi lại ảnh cho BQT' : 'Gửi ảnh chuyển khoản cho BQT'}
          </Button>
        </Flex>
      }
      width={560}
    >
      <Flex vertical align="center" gap={12}>
        <div
          style={{
            padding: 10,
            borderRadius: 14,
            background: '#FDF8EE',
            border: '1px solid rgba(212, 175, 55, 0.45)',
          }}
        >
          <img
            src={qrUrl}
            alt="Mã VietQR thanh toán BlueMoon"
            style={{ width: 220, height: 'auto', display: 'block', borderRadius: 10 }}
          />
        </div>

        <Descriptions bordered size="small" column={1} style={{ width: '100%' }}>
          <Descriptions.Item label="Ngân hàng">SAIGONBANK</Descriptions.Item>
          <Descriptions.Item label="Số tài khoản">000870406001484</Descriptions.Item>
          <Descriptions.Item label="Chủ tài khoản">UBMT TO QUOC VIET NAM</Descriptions.Item>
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

        <Divider style={{ margin: '6px 0' }}>Xác nhận ảnh đã chuyển khoản</Divider>

        <Flex vertical gap={10} style={{ width: '100%' }}>
          <Flex justify="space-between" align="center" wrap gap={8}>
            <Typography.Text type="secondary" style={{ fontSize: 12.5 }}>
              Sau khi chuyển khoản, tải ảnh chụp biên lai lên để Ban quản trị đối chiếu và xác nhận.
            </Typography.Text>
            <Button icon={<UploadOutlined />} onClick={() => fileInputRef.current?.click()}>
              {proofUrl ? 'Chọn ảnh khác' : 'Tải ảnh chuyển khoản'}
            </Button>
            <input
              ref={fileInputRef}
              type="file"
              accept="image/*"
              style={{ display: 'none' }}
              onChange={handleChooseFile}
            />
          </Flex>

          {bill.paymentProofUploadedAt && (
            <Typography.Text type="success" style={{ fontSize: 12 }}>
              Đã gửi ảnh lúc {formatDateTime(bill.paymentProofUploadedAt)}
            </Typography.Text>
          )}

          {proofUrl && (
            <Flex justify="center" style={{ padding: 8, background: '#fafafa', borderRadius: 10, border: '1px solid #f0f0f0' }}>
              <Image
                src={proofUrl}
                alt="Ảnh chứng từ chuyển khoản"
                style={{ maxHeight: 220, objectFit: 'contain', borderRadius: 8 }}
              />
            </Flex>
          )}

          <Input
            placeholder="Ghi chú thêm (tùy chọn, VD: Chuyển từ VCB lúc 20:15)"
            maxLength={250}
            value={note}
            onChange={(e) => setNote(e.target.value)}
          />
        </Flex>
      </Flex>
    </Modal>
  );
}

export default VietQrModal;
