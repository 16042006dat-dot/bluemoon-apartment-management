import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  App,
  Button,
  Card,
  DatePicker,
  Descriptions,
  Flex,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Space,
  Table,
  Typography,
} from 'antd';
import {
  ArrowLeftOutlined,
  DollarOutlined,
  HistoryOutlined,
  PlusOutlined,
  PrinterOutlined,
  ReloadOutlined,
} from '@ant-design/icons';
import dayjs from 'dayjs';
import axiosClient from '../api/axiosClient';
import ReceiptModal from '../components/ReceiptModal';
import { formatDate, formatMoney, moneyInputProps } from '../utils/format';
import { BILL_STATUS, PERIOD_STATUS, renderTag, toOptions } from '../utils/constants';

/** [ADMIN, KẾ TOÁN] Hóa đơn của 1 đợt thu: xác nhận thu tiền, xem lịch sử nộp. */
function FeePeriodDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { message } = App.useApp();
  const [form] = Form.useForm();

  const [period, setPeriod] = useState(null);
  const [bills, setBills] = useState([]);
  const [keyword, setKeyword] = useState('');
  const [status, setStatus] = useState(undefined);
  const [loading, setLoading] = useState(false);
  const [paying, setPaying] = useState(null); // hóa đơn đang thu tiền
  const [history, setHistory] = useState(null); // hóa đơn + lịch sử đang xem
  const [receiptBill, setReceiptBill] = useState(null); // hóa đơn đang in biên lai
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [detail, list] = await Promise.all([
        axiosClient.get(`/admin/fee-periods/${id}`),
        axiosClient.get('/admin/bills', { params: { feePeriodId: id } }),
      ]);
      setPeriod(detail);
      setBills(list);
    } catch (err) {
      message.error(err.message);
      if (err.status === 404) navigate('/fee-periods', { replace: true });
    } finally {
      setLoading(false);
    }
  }, [id, message, navigate]);

  useEffect(() => {
    load();
  }, [load]);

  const openPay = (bill) => {
    form.resetFields();
    form.setFieldsValue({ amountPaid: Number(bill.remaining) || undefined, paymentDate: dayjs() });
    setPaying(bill);
  };

  const handlePay = async () => {
    const values = await form.validateFields();
    setSaving(true);
    try {
      const { bill } = await axiosClient.post(`/admin/bills/${paying.id}/payments`, {
        ...values,
        paymentDate: values.paymentDate.format('YYYY-MM-DD'),
      });
      message.success(`Đã thu ${formatMoney(values.amountPaid)} của căn ${bill.apartmentCode}`);
      setPaying(null);
      load();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const openHistory = async (bill) => {
    try {
      setHistory(await axiosClient.get(`/admin/bills/${bill.id}`));
    } catch (err) {
      message.error(err.message);
    }
  };

  const generateMissing = async () => {
    try {
      const updated = await axiosClient.post(`/admin/fee-periods/${id}/bills`);
      const added = updated.billCount - period.billCount;
      message.success(added > 0 ? `Đã tạo thêm ${added} hóa đơn` : 'Mọi căn hộ đều đã có hóa đơn');
      load();
    } catch (err) {
      message.error(err.message);
    }
  };

  const voluntary = period?.calculationMethod === 'VOLUNTARY';
  const search = keyword.trim().toLowerCase();
  const visibleBills = bills.filter(
    (b) =>
      (!status || b.status === status) &&
      (!search || `${b.apartmentCode} ${b.ownerName || ''}`.toLowerCase().includes(search))
  );

  const columns = [
    { title: 'Căn hộ', dataIndex: 'apartmentCode' },
    { title: 'Chủ hộ', dataIndex: 'ownerName', render: (value) => value || '-' },
    ...(voluntary
      ? []
      : [
          { title: period?.vehicleType ? 'Số xe' : 'Số lượng', dataIndex: 'quantity', align: 'right' },
          { title: 'Phải nộp', dataIndex: 'amountDue', align: 'right', render: formatMoney },
        ]),
    { title: 'Đã nộp', dataIndex: 'amountPaid', align: 'right', render: formatMoney },
    ...(voluntary ? [] : [{ title: 'Còn thiếu', dataIndex: 'remaining', align: 'right', render: formatMoney }]),
    { title: 'Trạng thái', dataIndex: 'status', render: renderTag(BILL_STATUS) },
    {
      title: 'Thao tác',
      key: 'actions',
      render: (_, bill) => (
        <Space>
          {(voluntary || bill.status !== 'PAID') && (
            <Button size="small" type="primary" icon={<DollarOutlined />} onClick={() => openPay(bill)}>
              Thu tiền
            </Button>
          )}
          {Number(bill.amountPaid) > 0 && (
            <>
              <Button size="small" icon={<HistoryOutlined />} onClick={() => openHistory(bill)}>
                Lịch sử
              </Button>
              <Button size="small" icon={<PrinterOutlined />} onClick={() => setReceiptBill(bill)}>
                In biên lai
              </Button>
            </>
          )}
        </Space>
      ),
    },
  ];

  return (
    <Flex vertical gap="middle">
      <Card loading={!period}>
        {period && (
          <>
            <Flex justify="space-between" align="center" wrap gap="small" style={{ marginBottom: 16 }}>
              <Space>
                <Button aria-label="Quay lại" icon={<ArrowLeftOutlined />} onClick={() => navigate('/fee-periods')} />
                <Typography.Title level={4} style={{ margin: 0 }}>
                  {period.feeTypeName} - {period.name}
                </Typography.Title>
                {renderTag(PERIOD_STATUS)(period.status)}
              </Space>
              <Button icon={<PlusOutlined />} onClick={generateMissing}>
                Tạo hóa đơn còn thiếu
              </Button>
              <ReceiptModal bill={receiptBill} onClose={() => setReceiptBill(null)} />
    </Flex>
            <Descriptions column={{ xs: 1, sm: 2, lg: 3 }} size="small">
              <Descriptions.Item label="Thời gian">
                {formatDate(period.startDate)} - {formatDate(period.endDate)}
              </Descriptions.Item>
              <Descriptions.Item label="Đơn giá">{voluntary ? 'Tự nguyện' : formatMoney(period.unitPrice)}</Descriptions.Item>
              <Descriptions.Item label="Đã đóng">
                {period.paidCount}/{period.billCount} hóa đơn
              </Descriptions.Item>
              {!voluntary && <Descriptions.Item label="Phải thu">{formatMoney(period.totalDue)}</Descriptions.Item>}
              <Descriptions.Item label="Đã thu">{formatMoney(period.totalCollected)}</Descriptions.Item>
              {period.description && <Descriptions.Item label="Mô tả">{period.description}</Descriptions.Item>}
            </Descriptions>
          </>
        )}
      </Card>

      <Card>
        <Flex gap="small" wrap style={{ marginBottom: 16 }}>
          <Input.Search
            allowClear
            placeholder="Tìm căn hộ, chủ hộ"
            onChange={(e) => setKeyword(e.target.value)}
            style={{ width: 240 }}
          />
          <Select
            allowClear
            placeholder="Tất cả trạng thái"
            options={toOptions(BILL_STATUS)}
            value={status}
            onChange={setStatus}
            style={{ width: 180 }}
          />
          <Button icon={<ReloadOutlined />} onClick={load}>
            Tải lại
          </Button>
          <ReceiptModal bill={receiptBill} onClose={() => setReceiptBill(null)} />
    </Flex>
        <Table
          rowKey="id"
          columns={columns}
          dataSource={visibleBills}
          loading={loading}
          scroll={{ x: 900 }}
          pagination={{ showTotal: (total) => `${total} hóa đơn` }}
        />
      </Card>

      <Modal
        title={`Xác nhận thu tiền căn ${paying?.apartmentCode || ''}`}
        open={paying !== null}
        onOk={handlePay}
        onCancel={() => setPaying(null)}
        confirmLoading={saving}
        okText="Xác nhận đã thu"
        cancelText="Hủy"
        forceRender
      >
        {paying && !voluntary && (
          <Typography.Paragraph>
            Phải nộp <b>{formatMoney(paying.amountDue)}</b>, còn thiếu <b>{formatMoney(paying.remaining)}</b>.
          </Typography.Paragraph>
        )}
        <Form form={form} layout="vertical">
          <Form.Item name="amountPaid" label="Số tiền thực nộp (₫)" rules={[{ required: true, message: 'Nhập số tiền' }]}>
            <InputNumber
              min={1}
              max={voluntary || !paying ? undefined : Number(paying.remaining)}
              {...moneyInputProps}
            />
          </Form.Item>
          <Form.Item name="paymentDate" label="Ngày nộp" rules={[{ required: true, message: 'Chọn ngày nộp' }]}>
            <DatePicker
              format="DD/MM/YYYY"
              style={{ width: '100%' }}
              disabledDate={(date) => date.isAfter(dayjs(), 'day')}
            />
          </Form.Item>
          <Form.Item name="note" label="Ghi chú">
            <Input.TextArea rows={2} maxLength={255} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={`Lịch sử nộp tiền căn ${history?.bill.apartmentCode || ''}`}
        open={history !== null}
        onCancel={() => setHistory(null)}
        footer={<Button onClick={() => setHistory(null)}>Đóng</Button>}
        width={640}
      >
        <Table
          rowKey="id"
          size="small"
          pagination={false}
          dataSource={history?.payments || []}
          columns={[
            { title: 'Ngày nộp', dataIndex: 'paymentDate', render: formatDate },
            { title: 'Số tiền', dataIndex: 'amountPaid', align: 'right', render: formatMoney },
            { title: 'Người thu', dataIndex: 'collectorName' },
            { title: 'Ghi chú', dataIndex: 'note' },
          ]}
        />
      </Modal>
      <ReceiptModal bill={receiptBill} onClose={() => setReceiptBill(null)} />
    </Flex>
  );
}

export default FeePeriodDetail;
