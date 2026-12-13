import { useCallback, useEffect, useState } from 'react';
import {
  App,
  Button,
  Card,
  Descriptions,
  Flex,
  Form,
  Input,
  InputNumber,
  Modal,
  Popconfirm,
  Space,
  Table,
  Typography,
} from 'antd';
import {
  DeleteOutlined,
  EditOutlined,
  FileExcelOutlined,
  PlusOutlined,
  ReloadOutlined,
  TeamOutlined,
} from '@ant-design/icons';
import axiosClient from '../api/axiosClient';
import ResidentsModal from '../components/ResidentsModal';
import { APARTMENT_STATUS, renderTag } from '../utils/constants';
import { validateForm } from '../utils/form';

function Apartments() {
  const { message } = App.useApp();
  const [form] = Form.useForm();

  const [apartments, setApartments] = useState([]);
  const [loading, setLoading] = useState(false);
  const [floorFilter, setFloorFilter] = useState(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null); // null = thêm mới
  const [saving, setSaving] = useState(false);
  const [residentsOpen, setResidentsOpen] = useState(false);

  const loadApartments = useCallback(async () => {
    setLoading(true);
    try {
      const params = floorFilter ? { floor: floorFilter } : {};
      setApartments(await axiosClient.get('/admin/apartments', { params }));
    } catch (err) {
      message.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [floorFilter, message]);

  useEffect(() => {
    loadApartments();
  }, [loadApartments]);

  const openCreate = () => {
    setEditing(null);
    form.resetFields();
    setModalOpen(true);
  };

  const openEdit = (record) => {
    setEditing(record);
    form.setFieldsValue(record);
    setModalOpen(true);
  };

  /** Nhân khẩu vừa đổi: cập nhật số liệu trên form đang mở và trên bảng. */
  const handleResidentsChanged = (apartment) => {
    setEditing(apartment);
    setApartments((list) => list.map((a) => (a.id === apartment.id ? apartment : a)));
  };

  const handleSave = async () => {
    const values = await validateForm(form, message);
    if (!values) return;
    setSaving(true);
    try {
      if (editing) {
        await axiosClient.put(`/admin/apartments/${editing.id}`, values);
        message.success('Đã cập nhật căn hộ');
      } else {
        await axiosClient.post('/admin/apartments', values);
        message.success('Đã thêm căn hộ');
      }
      setModalOpen(false);
      loadApartments();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id) => {
    try {
      await axiosClient.delete(`/admin/apartments/${id}`);
      message.success('Đã xóa căn hộ');
      loadApartments();
    } catch (err) {
      message.error(err.message);
    }
  };

  const columns = [
    { title: 'Mã căn hộ', dataIndex: 'apartmentCode', sorter: (a, b) => a.apartmentCode.localeCompare(b.apartmentCode) },
    { title: 'Tầng', dataIndex: 'floor', width: 80, sorter: (a, b) => a.floor - b.floor },
    { title: 'Diện tích (m²)', dataIndex: 'area', width: 130, align: 'right' },
    { title: 'Chủ hộ', dataIndex: 'ownerName' },
    { title: 'Số điện thoại', dataIndex: 'phoneNumber' },
    { title: 'Nhân khẩu', dataIndex: 'numberOfMembers', width: 100, align: 'center' },
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      width: 110,
      render: renderTag(APARTMENT_STATUS),
    },
    {
      title: 'Thao tác',
      key: 'actions',
      width: 120,
      render: (_, record) => (
        <Flex gap="small">
          <Button size="small" icon={<EditOutlined />} onClick={() => openEdit(record)} />
          <Popconfirm
            title={`Xóa căn hộ ${record.apartmentCode}?`}
            okText="Xóa"
            cancelText="Hủy"
            onConfirm={() => handleDelete(record.id)}
          >
            <Button size="small" danger icon={<DeleteOutlined />} />
          </Popconfirm>
        </Flex>
      ),
    },
  ];

  return (
    <Card>
      <Flex justify="space-between" align="center" wrap gap="middle" style={{ marginBottom: 16 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Quản lý căn hộ
        </Typography.Title>
        <Flex gap="small">
          <InputNumber
            min={1}
            placeholder="Lọc theo tầng"
            value={floorFilter}
            onChange={setFloorFilter}
            style={{ width: 140 }}
          />
          <Button
            icon={<FileExcelOutlined />}
            onClick={async () => {
              try {
                const blob = await axiosClient.get('/admin/apartments/export', {
                  params: floorFilter ? { floor: floorFilter } : undefined,
                  responseType: 'blob',
                });
                const url = URL.createObjectURL(blob);
                const a = document.createElement('a');
                a.href = url;
                a.download = 'danh-sach-can-ho.xlsx';
                a.click();
                URL.revokeObjectURL(url);
              } catch (err) {
                message.error(err.message);
              }
            }}
          >
            Xuất Excel
          </Button>
          <Button icon={<ReloadOutlined />} onClick={loadApartments}>
            Tải lại
          </Button>
          <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
            Thêm căn hộ
          </Button>
        </Flex>
      </Flex>

      <Table
        rowKey="id"
        columns={columns}
        dataSource={apartments}
        loading={loading}
        pagination={{ pageSize: 10, showTotal: (total) => `Tổng ${total} căn hộ` }}
      />

      <Modal
        title={editing ? `Sửa căn hộ ${editing.apartmentCode}` : 'Thêm căn hộ'}
        open={modalOpen}
        onOk={handleSave}
        onCancel={() => setModalOpen(false)}
        confirmLoading={saving}
        okText="Lưu"
        cancelText="Hủy"
        forceRender
      >
        <Form form={form} layout="vertical">
          <Form.Item name="apartmentCode" label="Mã căn hộ" rules={[{ required: true, message: 'Nhập mã căn hộ' }]}>
            <Input placeholder="VD: A1201" />
          </Form.Item>
          <Flex gap="middle">
            <Form.Item name="floor" label="Tầng" rules={[{ required: true, message: 'Nhập tầng' }]} style={{ flex: 1 }}>
              <InputNumber min={1} style={{ width: '100%' }} />
            </Form.Item>
            <Form.Item
              name="area"
              label="Diện tích (m²)"
              rules={[{ required: true, message: 'Nhập diện tích' }]}
              style={{ flex: 1 }}
            >
              <InputNumber min={0.01} step={0.5} style={{ width: '100%' }} />
            </Form.Item>
          </Flex>
          <Form.Item name="phoneNumber" label="Số điện thoại">
            <Input />
          </Form.Item>
        </Form>
        {editing ? (
          <Descriptions column={1} size="small" bordered>
            <Descriptions.Item label="Chủ hộ">{editing.ownerName || '-'}</Descriptions.Item>
            <Descriptions.Item label="Trạng thái">{renderTag(APARTMENT_STATUS)(editing.status)}</Descriptions.Item>
            <Descriptions.Item label="Nhân khẩu">
              <Space>
                <b>{editing.numberOfMembers}</b>
                <Button size="small" icon={<TeamOutlined />} onClick={() => setResidentsOpen(true)}>
                  Xem chi tiết
                </Button>
              </Space>
            </Descriptions.Item>
          </Descriptions>
        ) : (
          <Typography.Text type="secondary">Lưu căn hộ xong, bấm Sửa để thêm nhân khẩu và chủ hộ.</Typography.Text>
        )}
      </Modal>

      <ResidentsModal
        apartmentId={editing?.id}
        open={residentsOpen}
        onClose={() => setResidentsOpen(false)}
        onChanged={handleResidentsChanged}
      />
    </Card>
  );
}

export default Apartments;
