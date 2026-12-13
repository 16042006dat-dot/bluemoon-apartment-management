import { useCallback, useEffect, useState } from 'react';
import { App, Button, Card, Flex, Form, Input, InputNumber, Modal, Popconfirm, Select, Space, Table, Typography } from 'antd';
import { DeleteOutlined, EditOutlined, PlusOutlined, ReloadOutlined } from '@ant-design/icons';
import axiosClient from '../api/axiosClient';
import { formatMoney, moneyInputProps } from '../utils/format';
import { validateForm } from '../utils/form';
import { CALCULATION_METHODS, VEHICLE_TYPES, renderTag, toOptions } from '../utils/constants';

const METHOD_HELP = {
  PER_M2: 'Tiền = diện tích căn hộ × đơn giá',
  FIXED: 'Mỗi hộ 1 lần đơn giá; nếu chọn loại xe thì tiền = số xe đang gửi × đơn giá',
  VOLUNTARY: 'Không có số tiền bắt buộc, hộ dân tự quyết định',
};

/** [ADMIN, KẾ TOÁN] Danh mục loại phí. */
function FeeTypes() {
  const { message } = App.useApp();
  const [form] = Form.useForm();
  const method = Form.useWatch('calculationMethod', form);

  const [feeTypes, setFeeTypes] = useState([]);
  const [loading, setLoading] = useState(false);
  const [editing, setEditing] = useState(null); // null = đóng, {} = thêm mới, record = sửa
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setFeeTypes(await axiosClient.get('/admin/fee-types'));
    } catch (err) {
      message.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [message]);

  useEffect(() => {
    load();
  }, [load]);

  const openForm = (record) => {
    form.resetFields();
    form.setFieldsValue(record || { calculationMethod: 'PER_M2' });
    setEditing(record || {});
  };

  const handleSave = async () => {
    const values = await validateForm(form, message);
    if (!values) return;
    const { name, description, unitPrice, calculationMethod, vehicleType } = values;
    setSaving(true);
    try {
      if (editing.id) {
        await axiosClient.put(`/admin/fee-types/${editing.id}`, { name, description, unitPrice });
        message.success('Đã cập nhật loại phí');
      } else {
        await axiosClient.post('/admin/fee-types', { name, description, unitPrice, calculationMethod, vehicleType });
        message.success('Đã thêm loại phí');
      }
      setEditing(null);
      load();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id) => {
    try {
      await axiosClient.delete(`/admin/fee-types/${id}`);
      message.success('Đã xóa loại phí');
      load();
    } catch (err) {
      message.error(err.message);
    }
  };

  const columns = [
    { title: 'Tên loại phí', dataIndex: 'name' },
    { title: 'Cách tính', dataIndex: 'calculationMethod', render: renderTag(CALCULATION_METHODS) },
    { title: 'Tính theo xe', dataIndex: 'vehicleType', render: renderTag(VEHICLE_TYPES) },
    {
      title: 'Đơn giá',
      dataIndex: 'unitPrice',
      align: 'right',
      render: (value, record) => (record.calculationMethod === 'VOLUNTARY' ? '-' : formatMoney(value)),
    },
    { title: 'Mô tả', dataIndex: 'description' },
    {
      title: 'Thao tác',
      key: 'actions',
      width: 100,
      render: (_, record) => (
        <Space>
          <Button size="small" aria-label="Sửa" icon={<EditOutlined />} onClick={() => openForm(record)} />
          <Popconfirm title={`Xóa ${record.name}?`} okText="Xóa" cancelText="Hủy" onConfirm={() => handleDelete(record.id)}>
            <Button size="small" danger aria-label="Xóa" icon={<DeleteOutlined />} />
          </Popconfirm>
        </Space>
      ),
    },
  ];

  const isNew = !editing?.id;

  return (
    <Card>
      <Flex justify="space-between" align="center" wrap gap="small" style={{ marginBottom: 16 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Loại phí
        </Typography.Title>
        <Flex gap="small">
          <Button icon={<ReloadOutlined />} onClick={load}>
            Tải lại
          </Button>
          <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm(null)}>
            Thêm loại phí
          </Button>
        </Flex>
      </Flex>

      <Table rowKey="id" columns={columns} dataSource={feeTypes} loading={loading} scroll={{ x: 800 }} />

      <Modal
        title={isNew ? 'Thêm loại phí' : 'Sửa loại phí'}
        open={editing !== null}
        onOk={handleSave}
        onCancel={() => setEditing(null)}
        confirmLoading={saving}
        okText="Lưu"
        cancelText="Hủy"
        forceRender
      >
        <Form form={form} layout="vertical">
          <Form.Item name="name" label="Tên loại phí" rules={[{ required: true, whitespace: true, message: 'Nhập tên loại phí' }]}>
            <Input maxLength={100} placeholder="VD: Phí dịch vụ" />
          </Form.Item>
          <Form.Item name="calculationMethod" label="Cách tính" extra={METHOD_HELP[method]}>
            <Select options={toOptions(CALCULATION_METHODS)} disabled={!isNew} />
          </Form.Item>
          {method === 'FIXED' && (
            <Form.Item name="vehicleType" label="Tính theo số xe">
              <Select allowClear placeholder="Không (thu theo hộ)" options={toOptions(VEHICLE_TYPES)} disabled={!isNew} />
            </Form.Item>
          )}
          {method !== 'VOLUNTARY' && (
            <Form.Item
              name="unitPrice"
              label="Đơn giá (₫)"
              rules={[{ required: true, message: 'Nhập đơn giá' }]}
              extra={isNew ? undefined : 'Chỉ áp dụng cho đợt thu tạo sau này, hóa đơn cũ giữ nguyên'}
            >
              <InputNumber min={1} {...moneyInputProps} />
            </Form.Item>
          )}
          <Form.Item name="description" label="Mô tả">
            <Input maxLength={255} />
          </Form.Item>
        </Form>
      </Modal>
    </Card>
  );
}

export default FeeTypes;
