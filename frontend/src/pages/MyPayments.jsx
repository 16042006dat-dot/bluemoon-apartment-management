import { useEffect, useState } from 'react';
import { Alert, Card, Descriptions, Flex, Table, Tag, Typography } from 'antd';
import axiosClient from '../api/axiosClient';
import { formatMoney } from '../utils/format';
import { BILL_STATUS, RESIDENT_STATUS, VEHICLE_TYPES, renderTag } from '../utils/constants';

/** Trang của cư dân: thông tin căn hộ và nhân khẩu, xe gửi, hóa đơn của mình. */
function MyPayments() {
  const [apartment, setApartment] = useState(null);
  const [bills, setBills] = useState([]);
  const [vehicles, setVehicles] = useState([]);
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
      width: 260,
      render: (note) => <div style={{ whiteSpace: 'pre-line' }}>{note}</div>,
    },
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
    </Flex>
  );
}

export default MyPayments;
