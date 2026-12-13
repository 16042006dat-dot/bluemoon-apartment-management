import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  App,
  Button,
  Card,
  DatePicker,
  Flex,
  Form,
  Input,
  InputNumber,
  Modal,
  Popconfirm,
  Progress,
  Select,
  Space,
  Table,
  Typography,
} from 'antd';
import { DeleteOutlined, EditOutlined, PlusOutlined, ReloadOutlined } from '@ant-design/icons';
import dayjs from 'dayjs';
import axiosClient from '../api/axiosClient';
import { DELETED_COLUMNS, DeletedSwitch, RestoreButton } from '../components/DeletedView';
import { formatDate, formatMoney, moneyInputProps } from '../utils/format';
import { validateForm } from '../utils/form';
import { PERIOD_STATUS, renderTag, toOptions } from '../utils/constants';

/** [ADMIN, KẾ TOÁN] Danh sách đợt thu; tạo đợt thu sẽ tự sinh hóa đơn cho các căn hộ. */
function FeePeriods() {
  const { message } = App.useApp();
  const navigate = useNavigate();
  const [form] = Form.useForm();
  const feeTypeId = Form.useWatch('feeTypeId', form);

  const [periods, setPeriods] = useState([]);
  const [feeTypes, setFeeTypes] = useState([]);
  const [filter, setFilter] = useState({});
  const [loading, setLoading] = useState(false);
  const [editing, setEditing] = useState(null); // null = đóng, {} = tạo mới, record = sửa
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setPeriods(await axiosClient.get('/admin/fee-periods', { params: filter }));
    } catch (err) {
      message.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [filter, message]);

  useEffect(() => {
    load();
  }, [load]);

  useEffect(() => {
    axiosClient
      .get('/admin/fee-types')
      .then(setFeeTypes)
      .catch((err) => message.error(err.message));
  }, [message]);

  const isNew = !editing?.id;
  const selectedType = feeTypes.find((t) => t.id === feeTypeId);
  const feeTypeOptions = feeTypes.map((t) => ({ value: t.id, label: t.name }));

  const openForm = (record) => {
    form.resetFields();
    form.setFieldsValue(
      record
        ? { ...record, range: [dayjs(record.startDate), dayjs(record.endDate)] }
        : { name: `Tháng ${dayjs().format('MM/YYYY')}`, range: [dayjs().startOf('month'), dayjs().endOf('month')] }
    );
    setEditing(record || {});
  };

  const handleSave = async () => {
    const values = await validateForm(form, message);
    if (!values) return;
    const body = {
      name: values.name,
      description: values.description,
      startDate: values.range[0].format('YYYY-MM-DD'),
      endDate: values.range[1].format('YYYY-MM-DD'),
    };
    setSaving(true);
    try {
      if (isNew) {
        const created = await axiosClient.post('/admin/fee-periods', {
          ...body,
          feeTypeId: values.feeTypeId,
          unitPrice: values.unitPrice,
        });
        message.success(`Đã tạo đợt thu và ${created.billCount} hóa đơn`);
        navigate(`/fee-periods/${created.id}`);
      } else {
        await axiosClient.put(`/admin/fee-periods/${editing.id}`, body);
        message.success('Đã cập nhật đợt thu');
        setEditing(null);
        load();
      }
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id) => {
    try {
      await axiosClient.delete(`/admin/fee-periods/${id}`);
      message.success('Đã xóa đợt thu');
      load();
    } catch (err) {
      message.error(err.message);
    }
  };

  const handleRestore = async (recordId) => {
    try {
      await axiosClient.post(`/admin/fee-periods/${recordId}/restore`);
      message.success('Đã khôi phục đợt thu cùng hóa đơn');
      load();
    } catch (err) {
      message.error(err.message);
    }
  };

  const columns = [
    {
      title: 'Đợt thu',
      dataIndex: 'name',
      render: (name, record) => (record.deletedAt ? name : <Link to={`/fee-periods/${record.id}`}>{name}</Link>),
    },
    { title: 'Loại phí', dataIndex: 'feeTypeName' },
    {
      title: 'Đơn giá',
      dataIndex: 'unitPrice',
      align: 'right',
      render: (value, record) => (record.calculationMethod === 'VOLUNTARY' ? 'Tự nguyện' : formatMoney(value)),
    },
    {
      title: 'Thời gian',
      key: 'range',
      render: (_, record) => `${formatDate(record.startDate)} - ${formatDate(record.endDate)}`,
    },
    { title: 'Trạng thái', dataIndex: 'status', render: renderTag(PERIOD_STATUS) },
    ...(filter.deleted
      ? DELETED_COLUMNS
      : [
          {
            title: 'Đã đóng',
            key: 'progress',
            width: 170,
            render: (_, record) => (
              <Progress
                size="small"
                percent={record.billCount ? Math.round((record.paidCount / record.billCount) * 100) : 0}
                format={() => `${record.paidCount}/${record.billCount}`}
              />
            ),
          },
          { title: 'Đã thu', dataIndex: 'totalCollected', align: 'right', render: formatMoney },
        ]),
    {
      title: 'Thao tác',
      key: 'actions',
      width: 130,
      render: (_, record) =>
        record.deletedAt ? (
          <RestoreButton onClick={() => handleRestore(record.id)} />
        ) : (
          <Space>
            <Button size="small" aria-label="Sửa" icon={<EditOutlined />} onClick={() => openForm(record)} />
            <Popconfirm
              title={`Xóa đợt thu ${record.name}?`}
              description="Hóa đơn của đợt này cũng bị xóa theo. Có thể khôi phục ở mục Đã xóa."
              okText="Xóa"
              cancelText="Hủy"
              onConfirm={() => handleDelete(record.id)}
            >
              <Button size="small" danger aria-label="Xóa" icon={<DeleteOutlined />} />
            </Popconfirm>
          </Space>
        ),
    },
  ];

  return (
    <Card>
      <Flex justify="space-between" align="center" wrap gap="small" style={{ marginBottom: 16 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Đợt thu
        </Typography.Title>
        <Flex gap="small" wrap>
          <DeletedSwitch
            value={filter.deleted}
            onChange={(deleted) => setFilter((f) => ({ ...f, deleted: deleted || undefined }))}
          />
          <Select
            allowClear
            placeholder="Tất cả loại phí"
            options={feeTypeOptions}
            onChange={(value) => setFilter((f) => ({ ...f, feeTypeId: value }))}
            style={{ width: 200 }}
          />
          <Select
            allowClear
            placeholder="Tất cả trạng thái"
            options={toOptions(PERIOD_STATUS)}
            onChange={(value) => setFilter((f) => ({ ...f, status: value }))}
            style={{ width: 170 }}
          />
          <Button icon={<ReloadOutlined />} onClick={load}>
            Tải lại
          </Button>
          <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm(null)}>
            Tạo đợt thu
          </Button>
        </Flex>
      </Flex>

      <Table rowKey="id" columns={columns} dataSource={periods} loading={loading} scroll={{ x: 1050 }} />

      <Modal
        title={isNew ? 'Tạo đợt thu' : 'Sửa đợt thu'}
        open={editing !== null}
        onOk={handleSave}
        onCancel={() => setEditing(null)}
        confirmLoading={saving}
        okText={isNew ? 'Tạo và sinh hóa đơn' : 'Lưu'}
        cancelText="Hủy"
        forceRender
      >
        <Form form={form} layout="vertical">
          {isNew && (
            <>
              <Form.Item name="feeTypeId" label="Loại phí" rules={[{ required: true, message: 'Chọn loại phí' }]}>
                <Select
                  options={feeTypeOptions}
                  placeholder="Chọn loại phí"
                  onChange={(id) => form.setFieldValue('unitPrice', feeTypes.find((t) => t.id === id)?.unitPrice)}
                />
              </Form.Item>
              {selectedType && selectedType.calculationMethod !== 'VOLUNTARY' && (
                <Form.Item
                  name="unitPrice"
                  label="Đơn giá đợt này (₫)"
                  rules={[{ required: true, message: 'Nhập đơn giá' }]}
                  extra={selectedType.vehicleType ? 'Nhân với số xe đang gửi; căn hộ không có xe sẽ không có hóa đơn' : undefined}
                >
                  <InputNumber min={1} {...moneyInputProps} />
                </Form.Item>
              )}
            </>
          )}
          <Form.Item name="name" label="Tên đợt thu" rules={[{ required: true, whitespace: true, message: 'Nhập tên đợt thu' }]}>
            <Input maxLength={100} placeholder="VD: Tháng 12/2026" />
          </Form.Item>
          <Form.Item name="range" label="Thời gian thu" rules={[{ required: true, message: 'Chọn thời gian' }]}>
            <DatePicker.RangePicker format="DD/MM/YYYY" style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="description" label="Mô tả">
            <Input maxLength={255} />
          </Form.Item>
        </Form>
      </Modal>
    </Card>
  );
}

export default FeePeriods;
