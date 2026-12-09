import { useEffect, useState } from 'react';
import { Alert, Card, Descriptions, Flex, Table, Tag, Typography } from 'antd';
import axiosClient from '../api/axiosClient';
import { formatDateTime, formatMoney } from '../utils/format';
import { VEHICLE_TYPES } from './Vehicles';

/** Trang của cư dân: thông tin căn hộ và các phiếu thu của mình. */
function MyPayments() {
  const [apartment, setApartment] = useState(null);
  const [payments, setPayments] = useState([]);
  const [vehicles, setVehicles] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    Promise.all([
      axiosClient.get('/user/my-apartment'),
      axiosClient.get('/user/my-payments'),
      axiosClient.get('/user/my-vehicles'),
    ])
      .then(([apt, list, vehicleList]) => {
        setVehicles(vehicleList);
        setApartment(apt);
        setPayments(list);
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, []);

  const unpaidTotal = payments
    .filter((p) => p.status === 'UNPAID')
    .reduce((sum, p) => sum + Number(p.amountDue || 0), 0);

  const columns = [
    { title: 'Loại phí', dataIndex: ['feeType', 'name'] },
    { title: 'Đợt thu', dataIndex: ['feePeriod', 'name'] },
    { title: 'Phải nộp', dataIndex: 'amountDue', align: 'right', render: formatMoney },
    { title: 'Đã nộp', dataIndex: 'amountPaid', align: 'right', render: formatMoney },
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      render: (status) =>
        status === 'PAID' ? <Tag color="green">Đã đóng</Tag> : <Tag color="red">Chưa đóng</Tag>,
    },
    { title: 'Ngày nộp', dataIndex: 'paymentDate', render: formatDateTime },
  ];

  if (error) {
    return <Alert type="warning" showIcon title={error} />;
  }

  return (
    <Flex vertical gap="middle">
      <Card loading={loading}>
        <Typography.Title level={4} style={{ marginTop: 0 }}>
          Căn hộ của tôi
        </Typography.Title>
        {apartment && (
          <Descriptions column={{ xs: 1, sm: 2, lg: 4 }}>
            <Descriptions.Item label="Mã căn hộ">{apartment.apartmentCode}</Descriptions.Item>
            <Descriptions.Item label="Tầng">{apartment.floor}</Descriptions.Item>
            <Descriptions.Item label="Diện tích">{apartment.area} m²</Descriptions.Item>
            <Descriptions.Item label="Còn phải đóng">
              <Typography.Text type={unpaidTotal > 0 ? 'danger' : 'success'} strong>
                {formatMoney(unpaidTotal)}
              </Typography.Text>
            </Descriptions.Item>
          </Descriptions>
        )}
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
              render: (type) => <Tag color={VEHICLE_TYPES[type]?.color}>{VEHICLE_TYPES[type]?.label || type}</Tag>,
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
      <Card title="Phiếu thu">
        <Table rowKey="id" columns={columns} dataSource={payments} loading={loading} pagination={{ pageSize: 10 }} />
      </Card>
    </Flex>
  );
}

export default MyPayments;
