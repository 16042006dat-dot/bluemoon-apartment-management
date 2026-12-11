import { useEffect, useState } from 'react';
import { Alert, Button, Card, Flex, Skeleton, Table, Tag, Typography } from 'antd';
import { PrinterOutlined } from '@ant-design/icons';
import { Sparkles } from 'lucide-react';
import axiosClient from '../api/axiosClient';
import MoonOrbit3D from '../components/MoonOrbit3D';
import ReceiptModal from '../components/ReceiptModal';
import { formatMoney } from '../utils/format';
import { BILL_STATUS, RESIDENT_STATUS, VEHICLE_TYPES, renderTag } from '../utils/constants';

/** Trang của cư dân: thông tin căn hộ và nhân khẩu, xe gửi, hóa đơn của mình. */
function MyPayments() {
  const [apartment, setApartment] = useState(null);
  const [bills, setBills] = useState([]);
  const [vehicles, setVehicles] = useState([]);
  const [receiptRecord, setReceiptRecord] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    Promise.all([
      axiosClient.get('/user/my-apartment'),
      axiosClient.get('/user/my-bills'),
      axiosClient.get('/user/my-vehicles'),
    ])
      .then(([apt, list, vehicleList]) => {
        setVehicles(vehicleList);
        setApartment(apt);
        setBills(list);
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, []);

  const unpaidTotal = bills.reduce((sum, bill) => sum + Number(bill.remaining || 0), 0);

  const columns = [
    { title: 'Loại phí', dataIndex: 'feeTypeName' },
    { title: 'Đợt thu', dataIndex: 'feePeriodName' },
    {
      title: 'Phải nộp',
      dataIndex: 'amountDue',
      align: 'right',
      render: (value) => (value === null ? 'Tự nguyện' : formatMoney(value)),
    },
    { title: 'Đã nộp', dataIndex: 'amountPaid', align: 'right', render: formatMoney },
    { title: 'Còn thiếu', dataIndex: 'remaining', align: 'right', render: formatMoney },
    { title: 'Trạng thái', dataIndex: 'status', render: renderTag(BILL_STATUS) },
    {
      title: 'Ghi chú',
      dataIndex: 'note',
      width: 240,
      render: (note) => <div style={{ whiteSpace: 'pre-line' }}>{note}</div>,
    },
    {
      title: 'Biên lai',
      key: 'receipt',
      width: 120,
      render: (_, bill) =>
        Number(bill.amountPaid) > 0 && (
          <Button size="small" icon={<PrinterOutlined />} onClick={() => setReceiptRecord(bill)}>
            In biên lai
          </Button>
        ),
    },
  ];

  if (error) {
    return <Alert type="warning" showIcon title={error} />;
  }

  return (
    <Flex vertical gap={20}>
      <div className="bm-welcome-banner">
        {loading ? (
          <Skeleton active paragraph={{ rows: 2 }} />
        ) : (
          <Flex justify="space-between" align="center" wrap gap={20} style={{ position: 'relative', zIndex: 2 }}>
            <div>
              <div className="bm-welcome-pill">
                <Sparkles size={13} color="#E5C158" />
                <span>BLUEMOON RESIDENCE · VIP SUITE</span>
              </div>
              <Typography.Title level={2} className="bm-welcome-title">
                Căn hộ {apartment?.apartmentCode || '—'}
              </Typography.Title>
              <Flex gap={28} wrap style={{ marginTop: 12 }}>
                <div>
                  <Typography.Text style={{ color: 'rgba(226, 232, 240, 0.72)', fontSize: 12, display: 'block' }}>
                    Tầng
                  </Typography.Text>
                  <Typography.Text strong style={{ color: '#FFFFFF', fontSize: 16 }}>
                    Tầng {apartment?.floor ?? '—'}
                  </Typography.Text>
                </div>
                <div>
                  <Typography.Text style={{ color: 'rgba(226, 232, 240, 0.72)', fontSize: 12, display: 'block' }}>
                    Diện tích
                  </Typography.Text>
                  <Typography.Text strong style={{ color: '#FFFFFF', fontSize: 16 }}>
                    {apartment?.area ?? '—'} m²
                  </Typography.Text>
                </div>
                <div>
                  <Typography.Text style={{ color: 'rgba(226, 232, 240, 0.72)', fontSize: 12, display: 'block' }}>
                    Còn phải đóng
                  </Typography.Text>
                  <Typography.Text strong style={{ color: unpaidTotal > 0 ? '#FCA5A5' : '#86EFAC', fontSize: 16 }}>
                    {formatMoney(unpaidTotal)}
                  </Typography.Text>
                </div>
              </Flex>
            </div>
            <MoonOrbit3D size={150} interactive={false} />
          </Flex>
        )}
      </div>
      <Card title={`Nhân khẩu (${apartment?.numberOfMembers ?? 0})`}>
        <Table
          rowKey="id"
          size="small"
          loading={loading}
          dataSource={apartment?.residents || []}
          pagination={false}
          locale={{ emptyText: 'Chưa có nhân khẩu' }}
          columns={[
            { title: 'Họ tên', dataIndex: 'fullName' },
            { title: 'Quan hệ', dataIndex: 'relation' },
            { title: 'Tình trạng', dataIndex: 'status', render: renderTag(RESIDENT_STATUS) },
          ]}
        />
      </Card>
      <Card title="Xe gửi">
        <Table
          rowKey="id"
          size="small"
          loading={loading}
          dataSource={vehicles}
          pagination={false}
          locale={{ emptyText: 'Căn hộ chưa đăng ký xe gửi' }}
          columns={[
            { title: 'Biển số', dataIndex: 'licensePlate' },
            {
              title: 'Loại xe',
              dataIndex: 'vehicleType',
              render: renderTag(VEHICLE_TYPES),
            },
            { title: 'Hãng / mẫu', dataIndex: 'brand' },
            { title: 'Phí / tháng', dataIndex: 'monthlyFee', align: 'right', render: formatMoney },
            {
              title: 'Trạng thái',
              dataIndex: 'active',
              render: (isActive) => (isActive ? <Tag color="green">Đang gửi</Tag> : <Tag>Ngừng gửi</Tag>),
            },
          ]}
        />
      </Card>
      <Card title="Hóa đơn">
        <Table rowKey="id" columns={columns} dataSource={bills} loading={loading} pagination={{ pageSize: 10 }} scroll={{ x: 900 }} />
      </Card>
      <ReceiptModal bill={receiptRecord} onClose={() => setReceiptRecord(null)} />
    </Flex>
  );
}

export default MyPayments;
