import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  App,
  Button,
  Card,
  Flex,
  Form,
  Input,
  Modal,
  Popconfirm,
  Select,
  Space,
  Statistic,
  Switch,
  Table,
  Tag,
  Typography,
} from 'antd';
import {
  DeleteOutlined,
  EditOutlined,
  FileExcelOutlined,
  PlusOutlined,
  ReloadOutlined,
} from '@ant-design/icons';
import axiosClient from '../api/axiosClient';
import { DELETED_COLUMNS, DeletedSwitch, RestoreButton } from '../components/DeletedView';
import { formatMoney } from '../utils/format';
import { validateForm } from '../utils/form';
import { VEHICLE_TYPES, renderTag, toOptions } from '../utils/constants';

/** [ADMIN] Quản lý xe gửi của các căn hộ. Tiền gửi xe = số xe đang gửi × đơn giá loại phí tương ứng. */
function Vehicles() {
  const { message } = App.useApp();
  const [form] = Form.useForm();

  const [vehicles, setVehicles] = useState([]);
  const [apartments, setApartments] = useState([]);
  const [apartmentId, setApartmentId] = useState(null);
  const [deleted, setDeleted] = useState(false); // đang xem danh sách xe đã xóa
  const [loading, setLoading] = useState(false);
  const [editing, setEditing] = useState(null); // null = đóng, {} = thêm mới, record = sửa
  const [submitting, setSubmitting] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const params = { apartmentId: apartmentId || undefined, deleted: deleted || undefined };
      setVehicles(await axiosClient.get('/admin/vehicles', { params }));
    } catch (err) {
      message.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [apartmentId, deleted, message]);

  useEffect(() => {
    axiosClient
      .get('/admin/apartments')
      .then((list) => setApartments([...list].sort((a, b) => a.apartmentCode.localeCompare(b.apartmentCode))))
      .catch((err) => message.error(err.message));
  }, [message]);

  useEffect(() => {
    load();
  }, [load]);

  const apartmentOptions = useMemo(
    () => apartments.map((a) => ({ value: a.id, label: `${a.apartmentCode}${a.ownerName ? ` - ${a.ownerName}` : ''}` })),
    [apartments]
  );

  const active = vehicles.filter((v) => v.active);
  const totalMonthlyFee = active.reduce((sum, v) => sum + Number(v.monthlyFee || 0), 0);

  const openForm = (record) => {
    setEditing(record || {});
    form.setFieldsValue(
      record
        ? {
            apartmentId: record.apartmentId,
            licensePlate: record.licensePlate,
            vehicleType: record.vehicleType,
            brand: record.brand,
            active: record.active,
          }
        : { apartmentId, vehicleType: 'MOTORBIKE', active: true, licensePlate: undefined, brand: undefined }
    );
  };

  const handleSave = async () => {
    const values = await validateForm(form, message);
    if (!values) return;
    setSubmitting(true);
    try {
      if (editing?.id) {
        await axiosClient.put(`/admin/vehicles/${editing.id}`, values);
        message.success('Đã cập nhật xe');
      } else {
        await axiosClient.post('/admin/vehicles', values);
        message.success('Đã thêm xe');
      }
      setEditing(null);
      load();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id) => {
    try {
      await axiosClient.delete(`/admin/vehicles/${id}`);
      message.success('Đã xóa xe');
      load();
    } catch (err) {
      message.error(err.message);
    }
  };

  const handleRestore = async (recordId) => {
    try {
      await axiosClient.post(`/admin/vehicles/${recordId}/restore`);
      message.success('Đã khôi phục xe');
      load();
    } catch (err) {
      message.error(err.message);
    }
  };

  const columns = [
    { title: 'Căn hộ', dataIndex: 'apartmentCode' },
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
    ...(deleted ? DELETED_COLUMNS : []),
    {
      title: 'Thao tác',
      key: 'actions',
      render: (_, record) =>
        record.deletedAt ? (
          <RestoreButton onClick={() => handleRestore(record.id)} />
        ) : (
          <Space>
            <Button size="small" icon={<EditOutlined />} onClick={() => openForm(record)} />
            <Popconfirm
              title={`Xóa xe ${record.licensePlate}?`}
              description="Tiền gửi xe đã nộp trong đợt này không được hoàn lại. Có thể khôi phục xe ở mục Đã xóa."
              okText="Xóa"
              cancelText="Hủy"
              onConfirm={() => handleDelete(record.id)}
            >
              <Button size="small" danger icon={<DeleteOutlined />} />
            </Popconfirm>
          </Space>
        ),
    },
  ];

  return (
    <Card>
      <Flex justify="space-between" align="center" wrap gap="small" style={{ marginBottom: 16 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Xe gửi
        </Typography.Title>
        <Flex gap="small" wrap>
          <DeletedSwitch value={deleted} onChange={setDeleted} />
          <Select
            allowClear
            showSearch
            optionFilterProp="label"
            placeholder="Tất cả căn hộ"
            options={apartmentOptions}
            value={apartmentId}
            onChange={setApartmentId}
            style={{ width: 240 }}
          />
          {!deleted && (
            <Button
              icon={<FileExcelOutlined />}
              onClick={async () => {
                try {
                  const blob = await axiosClient.get('/admin/vehicles/export', {
                    params: apartmentId ? { apartmentId } : undefined,
                    responseType: 'blob',
                  });
                  const url = URL.createObjectURL(blob);
                  const a = document.createElement('a');
                  a.href = url;
                  a.download = 'danh-sach-phuong-tien.xlsx';
                  a.click();
                  URL.revokeObjectURL(url);
                } catch (err) {
                  message.error(err.message);
                }
              }}
            >
              Xuất Excel
            </Button>
          )}
          <Button icon={<ReloadOutlined />} onClick={load}>
            Tải lại
          </Button>
          <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm(null)}>
            Thêm xe
          </Button>
        </Flex>
      </Flex>

      {!deleted && (
        <Flex gap="large" wrap style={{ marginBottom: 16 }}>
          <Statistic title="Xe máy đang gửi" value={active.filter((v) => v.vehicleType === 'MOTORBIKE').length} />
          <Statistic title="Ô tô đang gửi" value={active.filter((v) => v.vehicleType === 'CAR').length} />
          <Statistic title="Tổng phí gửi xe / tháng" value={formatMoney(totalMonthlyFee)} />
        </Flex>
      )}

      <Table rowKey="id" columns={columns} dataSource={vehicles} loading={loading} />

      <Modal
        title={editing?.id ? 'Sửa xe' : 'Thêm xe'}
        open={editing !== null}
        onOk={handleSave}
        onCancel={() => setEditing(null)}
        confirmLoading={submitting}
        okText="Lưu"
        cancelText="Hủy"
        forceRender
      >
        <Form form={form} layout="vertical">
          <Form.Item name="apartmentId" label="Căn hộ" rules={[{ required: true, message: 'Chọn căn hộ' }]}>
            <Select showSearch optionFilterProp="label" options={apartmentOptions} />
          </Form.Item>
          <Form.Item name="licensePlate" label="Biển số" rules={[{ required: true, message: 'Nhập biển số' }]}>
            <Input placeholder="VD: 29A-123.45" maxLength={20} />
          </Form.Item>
          <Form.Item
            name="vehicleType"
            label="Loại xe"
            rules={[{ required: true, message: 'Chọn loại xe' }]}
            extra="Đổi loại xe sẽ tự cập nhật hóa đơn của đợt thu đang mở: tăng tiền thì truy thu, giảm tiền thì không hoàn"
          >
            <Select options={toOptions(VEHICLE_TYPES)} />
          </Form.Item>
          <Form.Item name="brand" label="Hãng / mẫu xe">
            <Input placeholder="VD: Honda Vision" />
          </Form.Item>
          <Form.Item name="active" label="Đang gửi" valuePropName="checked">
            <Switch />
          </Form.Item>
        </Form>
      </Modal>
    </Card>
  );
}

export default Vehicles;
