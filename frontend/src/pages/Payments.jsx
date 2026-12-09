import { useCallback, useEffect, useState } from 'react';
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
  Select,
  Table,
  Tag,
  Typography,
} from 'antd';
import { DollarOutlined, PlusOutlined, ReloadOutlined, ThunderboltOutlined } from '@ant-design/icons';
import axiosClient from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';
import { formatDateTime, formatMoney } from '../utils/format';

const METHOD_OPTIONS = [
  { value: 'PER_M2', label: 'Theo m² (Diện tích × Đơn giá)' },
  { value: 'FIXED', label: 'Cố định mỗi hộ' },
  { value: 'VOLUNTARY', label: 'Tự nguyện' },
  { value: 'PER_VEHICLE', label: 'Theo số xe gửi (70.000đ/xe máy, 1.200.000đ/ô tô)' },
];

const STATUS_OPTIONS = [
  { value: 'UNPAID', label: 'Chưa đóng' },
  { value: 'PAID', label: 'Đã đóng' },
];

function Payments() {
  const { message } = App.useApp();
  const { user } = useAuth();
  const [generateForm] = Form.useForm();
  const [payForm] = Form.useForm();
  const [feeTypeForm] = Form.useForm();
  const [periodForm] = Form.useForm();

  const [payments, setPayments] = useState([]);
  const [feeTypes, setFeeTypes] = useState([]);
  const [periods, setPeriods] = useState([]);
  const [loading, setLoading] = useState(false);
  const [periodFilter, setPeriodFilter] = useState(null);
  const [statusFilter, setStatusFilter] = useState(null);

  // Modal đang mở: 'generate' | 'pay' | 'feeType' | 'period' | null
  const [openModal, setOpenModal] = useState(null);
  const [payingRecord, setPayingRecord] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const loadOptions = useCallback(async () => {
    try {
      const [types, periodList] = await Promise.all([
        axiosClient.get('/admin/fee-types'),
        axiosClient.get('/admin/fee-periods'),
      ]);
      setFeeTypes(types);
      setPeriods(periodList);
    } catch (err) {
      message.error(err.message);
    }
  }, [message]);

  const loadPayments = useCallback(async () => {
    setLoading(true);
    try {
      const params = {};
      if (periodFilter) params.periodId = periodFilter;
      if (statusFilter) params.status = statusFilter;
      setPayments(await axiosClient.get('/admin/payments', { params }));
    } catch (err) {
      message.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [periodFilter, statusFilter, message]);

  useEffect(() => {
    loadOptions();
  }, [loadOptions]);

  useEffect(() => {
    loadPayments();
  }, [loadPayments]);

  const closeModal = () => {
    setOpenModal(null);
    setPayingRecord(null);
  };

  /** Gửi form, hiện thông báo, đóng modal và tải lại dữ liệu. */
  const submit = async (form, request, successMessage, reload) => {
    const values = await form.validateFields();
    setSubmitting(true);
    try {
      const result = await request(values);
      message.success(typeof successMessage === 'function' ? successMessage(result) : successMessage);
      closeModal();
      reload();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const openForm = (name, form, initialValues = {}) => {
    form.resetFields();
    form.setFieldsValue(initialValues);
    setOpenModal(name);
  };

  const openPay = (record) => {
    setPayingRecord(record);
    openForm('pay', payForm, {
      amountPaid: Number(record.amountDue),
      collectedBy: user?.fullName || user?.username,
    });
  };

  const handleGenerate = () =>
    submit(
      generateForm,
      (values) => axiosClient.post('/admin/payments/generate-all', values),
      (res) => `Đã tạo ${res.created} phiếu thu, bỏ qua ${res.skipped} căn (đã có phiếu hoặc không có xe gửi)`,
      loadPayments
    );

  const handlePay = () =>
    submit(
      payForm,
      (values) => axiosClient.put(`/admin/payments/${payingRecord.id}/pay`, values),
      'Đã xác nhận thu tiền',
      loadPayments
    );

  const handleCreateFeeType = () =>
    submit(feeTypeForm, (values) => axiosClient.post('/admin/fee-types', values), 'Đã thêm loại phí', loadOptions);

  const handleCreatePeriod = () =>
    submit(
      periodForm,
      ({ range, ...rest }) =>
        axiosClient.post('/admin/fee-periods', {
          ...rest,
          startDate: range[0].format('YYYY-MM-DD'),
          endDate: range[1].format('YYYY-MM-DD'),
        }),
      'Đã thêm đợt thu',
      loadOptions
    );

  const columns = [
    { title: 'Căn hộ', dataIndex: ['apartment', 'apartmentCode'], width: 100 },
    { title: 'Loại phí', dataIndex: ['feeType', 'name'] },
    { title: 'Đợt thu', dataIndex: ['feePeriod', 'name'] },
    { title: 'Phải nộp', dataIndex: 'amountDue', align: 'right', render: formatMoney },
    { title: 'Thực nộp', dataIndex: 'amountPaid', align: 'right', render: formatMoney },
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      width: 110,
      render: (status) =>
        status === 'PAID' ? <Tag color="green">Đã đóng</Tag> : <Tag color="red">Chưa đóng</Tag>,
    },
    { title: 'Ngày nộp', dataIndex: 'paymentDate', render: formatDateTime },
    { title: 'Người thu', dataIndex: 'collectedBy' },
    {
      title: 'Thao tác',
      key: 'actions',
      width: 110,
      render: (_, record) =>
        record.status === 'UNPAID' && (
          <Button size="small" type="primary" icon={<DollarOutlined />} onClick={() => openPay(record)}>
            Thu tiền
          </Button>
        ),
    },
  ];

  const feeTypeOptions = feeTypes.map((t) => ({ value: t.id, label: t.name }));
  const periodOptions = periods.map((p) => ({ value: p.id, label: p.name }));

  return (
    <Card>
      <Flex justify="space-between" align="center" wrap gap="middle" style={{ marginBottom: 16 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Quản lý thu phí
        </Typography.Title>
        <Flex gap="small" wrap>
          <Button icon={<PlusOutlined />} onClick={() => openForm('feeType', feeTypeForm, { calculationMethod: 'PER_M2' })}>
            Loại phí
          </Button>
          <Button icon={<PlusOutlined />} onClick={() => openForm('period', periodForm)}>
            Đợt thu
          </Button>
          <Button
            type="primary"
            icon={<ThunderboltOutlined />}
            onClick={() => openForm('generate', generateForm, { feePeriodId: periodFilter ?? undefined })}
          >
            Tạo phiếu thu hàng loạt
          </Button>
        </Flex>
      </Flex>

      <Flex gap="small" wrap style={{ marginBottom: 16 }}>
        <Select
          allowClear
          placeholder="Tất cả đợt thu"
          options={periodOptions}
          value={periodFilter}
          onChange={setPeriodFilter}
          style={{ width: 220 }}
        />
        <Select
          allowClear
          placeholder="Tất cả trạng thái"
          options={STATUS_OPTIONS}
          value={statusFilter}
          onChange={setStatusFilter}
          style={{ width: 180 }}
        />
        <Button icon={<ReloadOutlined />} onClick={loadPayments}>
          Tải lại
        </Button>
      </Flex>

      <Table
        rowKey="id"
        columns={columns}
        dataSource={payments}
        loading={loading}
        scroll={{ x: 1000 }}
        pagination={{ pageSize: 10, showTotal: (total) => `Tổng ${total} phiếu thu` }}
      />

      {/* Tạo phiếu thu hàng loạt */}
      <Modal
        title="Tạo phiếu thu hàng loạt"
        open={openModal === 'generate'}
        onOk={handleGenerate}
        onCancel={closeModal}
        confirmLoading={submitting}
        okText="Tạo"
        cancelText="Hủy"
        forceRender
      >
        <Typography.Paragraph type="secondary">
          Tạo phiếu "Chưa đóng" cho tất cả căn hộ. Căn hộ đã có phiếu của loại phí và đợt thu này sẽ được bỏ qua.
        </Typography.Paragraph>
        <Form form={generateForm} layout="vertical">
          <Form.Item name="feeTypeId" label="Loại phí" rules={[{ required: true, message: 'Chọn loại phí' }]}>
            <Select options={feeTypeOptions} placeholder="Chọn loại phí" />
          </Form.Item>
          <Form.Item name="feePeriodId" label="Đợt thu" rules={[{ required: true, message: 'Chọn đợt thu' }]}>
            <Select options={periodOptions} placeholder="Chọn đợt thu" />
          </Form.Item>
        </Form>
      </Modal>

      {/* Xác nhận thu tiền */}
      <Modal
        title={payingRecord ? `Thu tiền căn hộ ${payingRecord.apartment.apartmentCode}` : 'Thu tiền'}
        open={openModal === 'pay'}
        onOk={handlePay}
        onCancel={closeModal}
        confirmLoading={submitting}
        okText="Xác nhận đã thu"
        cancelText="Hủy"
        forceRender
      >
        {payingRecord && (
          <Typography.Paragraph>
            {payingRecord.feeType.name} - {payingRecord.feePeriod.name}. Phải nộp:{' '}
            <b>{formatMoney(payingRecord.amountDue)}</b>
          </Typography.Paragraph>
        )}
        <Form form={payForm} layout="vertical">
          <Form.Item name="amountPaid" label="Số tiền thực nộp (₫)" rules={[{ required: true, message: 'Nhập số tiền' }]}>
            <InputNumber
              min={0}
              step={1000}
              style={{ width: '100%' }}
              formatter={(v) => `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')}
              parser={(v) => v.replace(/\./g, '')}
            />
          </Form.Item>
          <Form.Item name="collectedBy" label="Người thu" rules={[{ required: true, message: 'Nhập tên người thu' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="note" label="Ghi chú">
            <Input.TextArea rows={2} />
          </Form.Item>
        </Form>
      </Modal>

      {/* Thêm loại phí */}
      <Modal
        title="Thêm loại phí"
        open={openModal === 'feeType'}
        onOk={handleCreateFeeType}
        onCancel={closeModal}
        confirmLoading={submitting}
        okText="Lưu"
        cancelText="Hủy"
        forceRender
      >
        <Form form={feeTypeForm} layout="vertical">
          <Form.Item name="name" label="Tên loại phí" rules={[{ required: true, message: 'Nhập tên loại phí' }]}>
            <Input placeholder="VD: Phí dịch vụ" />
          </Form.Item>
          <Form.Item name="calculationMethod" label="Cách tính">
            <Select options={METHOD_OPTIONS} />
          </Form.Item>
          <Form.Item
            name="unitPrice"
            label="Đơn giá (₫)"
            rules={[{ required: true, message: 'Nhập đơn giá' }]}
            extra="Phí gửi xe (Theo số xe gửi) không dùng đơn giá, có thể nhập 0"
          >
            <InputNumber min={0} step={1000} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="description" label="Mô tả">
            <Input />
          </Form.Item>
        </Form>
      </Modal>

      {/* Thêm đợt thu */}
      <Modal
        title="Thêm đợt thu"
        open={openModal === 'period'}
        onOk={handleCreatePeriod}
        onCancel={closeModal}
        confirmLoading={submitting}
        okText="Lưu"
        cancelText="Hủy"
        forceRender
      >
        <Form form={periodForm} layout="vertical">
          <Form.Item name="name" label="Tên đợt thu" rules={[{ required: true, message: 'Nhập tên đợt thu' }]}>
            <Input placeholder="VD: Tháng 12/2026" />
          </Form.Item>
          <Form.Item name="range" label="Thời gian thu" rules={[{ required: true, message: 'Chọn thời gian' }]}>
            <DatePicker.RangePicker format="DD/MM/YYYY" style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="description" label="Mô tả">
            <Input />
          </Form.Item>
        </Form>
      </Modal>
    </Card>
  );
}

export default Payments;
