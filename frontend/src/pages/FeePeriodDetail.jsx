import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  Alert,
  App,
  Button,
  Card,
  DatePicker,
  Descriptions,
  Flex,
  Form,
  Image,
  Input,
  InputNumber,
  Modal,
  Popconfirm,
  Select,
  Space,
  Table,
  Tag,
  Typography,
} from 'antd';
import {
  ArrowLeftOutlined,
  DeleteOutlined,
  DollarOutlined,
  EditOutlined,
  FileImageOutlined,
  HistoryOutlined,
  MailOutlined,
  PlusOutlined,
  PrinterOutlined,
  ReloadOutlined,
  RollbackOutlined,
} from '@ant-design/icons';
import dayjs from 'dayjs';
import axiosClient, { resolveImageUrl } from '../api/axiosClient';
import ReceiptModal from '../components/ReceiptModal';
import { DELETED_COLUMNS, DeletedSwitch, RestoreButton } from '../components/DeletedView';
import { formatDate, formatDateTime, formatMoney, moneyInputProps } from '../utils/format';
import { validateForm } from '../utils/form';
import { BILL_STATUS, PERIOD_STATUS, renderTag, toOptions } from '../utils/constants';

/** Lý do hóa đơn thay đổi: thêm / đổi / xóa xe, truy thu, hoàn tiền. */
const NOTE_COLUMN = {
  title: 'Ghi chú',
  dataIndex: 'note',
  width: 260,
  render: (note) => <div style={{ whiteSpace: 'pre-line' }}>{note}</div>,
};

/** [ADMIN, KẾ TOÁN] Hóa đơn của 1 đợt thu: xác nhận thu tiền, xem lịch sử nộp. */
function FeePeriodDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { message } = App.useApp();
  const [form] = Form.useForm();
  const [refundForm] = Form.useForm();
  const [amountForm] = Form.useForm();

  const [period, setPeriod] = useState(null);
  const [bills, setBills] = useState([]);
  const [keyword, setKeyword] = useState('');
  const [status, setStatus] = useState(undefined);
  const [loading, setLoading] = useState(false);
  const [paying, setPaying] = useState(null); // hóa đơn đang thu tiền
  const [editingAmount, setEditingAmount] = useState(null); // hóa đơn đang nhập/sửa số tiền thu hộ
  const [history, setHistory] = useState(null); // hóa đơn + lịch sử đang xem
  const [proofBill, setProofBill] = useState(null); // hóa đơn đang xem ảnh chuyển khoản cư dân gửi
  const [receiptBill, setReceiptBill] = useState(null); // hóa đơn đang in biên lai
  const [refunding, setRefunding] = useState(null); // hóa đơn đang hoàn tiền
  const [deleted, setDeleted] = useState(false); // đang xem hóa đơn đã xóa
  const [saving, setSaving] = useState(false);
  const [notifying, setNotifying] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [detail, list] = await Promise.all([
        axiosClient.get(`/admin/fee-periods/${id}`),
        axiosClient.get('/admin/bills', { params: { feePeriodId: id, deleted: deleted || undefined } }),
      ]);
      setPeriod(detail);
      setBills(list);
    } catch (err) {
      message.error(err.message);
      if (err.status === 404) navigate('/fee-periods', { replace: true });
    } finally {
      setLoading(false);
    }
  }, [id, deleted, message, navigate]);

  useEffect(() => {
    load();
  }, [load]);

  const openPay = (bill) => {
    form.resetFields();
    form.setFieldsValue({ amountPaid: Number(bill.remaining) || undefined, paymentDate: dayjs() });
    setPaying(bill);
  };

  const handlePay = async () => {
    const values = await validateForm(form, message);
    if (!values) return;
    setSaving(true);
    try {
      const { bill } = await axiosClient.post(`/admin/bills/${paying.id}/payments`, {
        ...values,
        paymentDate: values.paymentDate.format('YYYY-MM-DD'),
      });
      message.success(`Đã thu ${formatMoney(values.amountPaid)} của căn ${bill.apartmentCode}`);
      setPaying(null);
      window.dispatchEvent(new Event('bluemoon:refresh-alerts'));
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

  const openRefund = (bill) => {
    refundForm.resetFields();
    refundForm.setFieldsValue({ amount: undefined, reason: '' });
    setHistory(null);
    setRefunding(bill);
  };

  const handleRefund = async () => {
    const values = await validateForm(refundForm, message);
    if (!values) return;
    setSaving(true);
    try {
      await axiosClient.post(`/admin/bills/${refunding.id}/refunds`, values);
      message.success(`Đã ghi nhận hoàn ${formatMoney(values.amount)} cho căn ${refunding.apartmentCode}`);
      setRefunding(null);
      load();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (billId) => {
    try {
      await axiosClient.delete(`/admin/bills/${billId}`);
      message.success('Đã xóa hóa đơn');
      load();
    } catch (err) {
      message.error(err.message);
    }
  };

  const handleRestore = async (recordId) => {
    try {
      await axiosClient.post(`/admin/bills/${recordId}/restore`);
      message.success('Đã khôi phục hóa đơn');
      load();
    } catch (err) {
      message.error(err.message);
    }
  };

  const openEditAmount = (bill) => {
    amountForm.resetFields();
    amountForm.setFieldsValue({
      quantity: bill.quantity != null ? Number(bill.quantity) : 1,
      amountDue: bill.amountDue != null ? Number(bill.amountDue) : undefined,
      note: bill.note || '',
    });
    setEditingAmount(bill);
  };

  const handleSaveAmount = async () => {
    const values = await validateForm(amountForm, message);
    if (!values) return;
    setSaving(true);
    try {
      await axiosClient.put(`/admin/bills/${editingAmount.id}/amount`, values);
      message.success(`Đã cập nhật số tiền căn ${editingAmount.apartmentCode}`);
      setEditingAmount(null);
      load();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleNotifyUnpaid = async () => {
    setNotifying(true);
    try {
      const res = await axiosClient.post(`/admin/fee-periods/${id}/notify`);
      message.success(res.message || 'Đã gửi thông báo thu phí');
    } catch (err) {
      message.error(err.message);
    } finally {
      setNotifying(false);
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
  const pendingProofBills = bills.filter((b) => !deleted && b.paymentProofUrl && b.status !== 'PAID');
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
          {
            title: 'Phải nộp',
            dataIndex: 'amountDue',
            align: 'right',
            render: (val) => (val == null ? <Tag color="purple">Chưa nhập</Tag> : formatMoney(val)),
          },
        ]),
    { title: 'Đã nộp', dataIndex: 'amountPaid', align: 'right', render: formatMoney },
    ...(voluntary ? [] : [{ title: 'Còn thiếu', dataIndex: 'remaining', align: 'right', render: formatMoney }]),
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      render: (val, bill) => (
        <Space direction="vertical" size={2}>
          {renderTag(BILL_STATUS)(val)}
          {bill.paymentProofUrl && bill.status !== 'PAID' && <Tag color="blue">Có ảnh CK</Tag>}
        </Space>
      ),
    },
    ...(period?.vehicleType || bills.some((b) => b.note) ? [NOTE_COLUMN] : []),
    ...(deleted ? DELETED_COLUMNS : []),
    {
      title: 'Thao tác',
      key: 'actions',
      render: (_, bill) => (
        <Space>
          {deleted && <RestoreButton onClick={() => handleRestore(bill.id)} />}
          {!deleted && (voluntary || bill.status !== 'PAID') && (
            <Button size="small" type="primary" icon={<DollarOutlined />} onClick={() => openPay(bill)}>
              Thu tiền
            </Button>
          )}
          {!deleted && !voluntary && (
            <Button size="small" icon={<EditOutlined />} onClick={() => openEditAmount(bill)}>
              Nhập tiền
            </Button>
          )}
          {!deleted && Number(bill.amountPaid) > 0 && (
            <Button size="small" icon={<RollbackOutlined />} onClick={() => openRefund(bill)}>
              Hoàn tiền
            </Button>
          )}
          {bill.paymentProofUrl && (
            <Button size="small" icon={<FileImageOutlined />} onClick={() => setProofBill(bill)}>
              Xem ảnh CK
            </Button>
          )}
          <Button size="small" icon={<HistoryOutlined />} onClick={() => openHistory(bill)}>
            Lịch sử
          </Button>
          {Number(bill.amountPaid) > 0 && (
            <Button size="small" icon={<PrinterOutlined />} onClick={() => setReceiptBill(bill)}>
              In biên lai
            </Button>
          )}
          {!deleted && Number(bill.amountPaid) === 0 && (
            <Popconfirm
              title={`Xóa hóa đơn căn ${bill.apartmentCode}?`}
              description="Có thể khôi phục ở mục Đã xóa."
              okText="Xóa"
              cancelText="Hủy"
              onConfirm={() => handleDelete(bill.id)}
            >
              <Button size="small" danger aria-label="Xóa" icon={<DeleteOutlined />} />
            </Popconfirm>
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
              <Space wrap>
                <Popconfirm
                  title="Gửi email thông báo thu phí?"
                  description="Hệ thống sẽ gửi nhắc nộp tới các hộ chưa đóng đủ trong đợt thu này."
                  okText="Gửi ngay"
                  cancelText="Hủy"
                  onConfirm={handleNotifyUnpaid}
                >
                  <Button icon={<MailOutlined />} loading={notifying}>
                    Gửi thông báo nhắc nợ
                  </Button>
                </Popconfirm>
                <Button icon={<PlusOutlined />} onClick={generateMissing}>
                  Tạo hóa đơn còn thiếu
                </Button>
              </Space>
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
        {pendingProofBills.length > 0 && (
          <Alert
            type="info"
            showIcon
            style={{ marginBottom: 16 }}
            title={`Có ${pendingProofBills.length} hóa đơn cư dân đã gửi chứng từ chuyển khoản chờ xác nhận: ${pendingProofBills
              .map((b) => b.apartmentCode)
              .join(', ')}. Bấm "Xem ảnh CK" hoặc "Thu tiền" để xác nhận.`}
          />
        )}
        <Flex gap="small" wrap style={{ marginBottom: 16 }}>
          <DeletedSwitch value={deleted} onChange={setDeleted} />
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
          <Modal
        title={`Ảnh chứng từ chuyển khoản — Căn ${proofBill?.apartmentCode || ''}`}
        open={proofBill !== null}
        onCancel={() => setProofBill(null)}
        width={560}
        footer={
          <Space>
            {proofBill && !deleted && (voluntary || proofBill.status !== 'PAID') && (
              <Button
                type="primary"
                icon={<DollarOutlined />}
                onClick={() => {
                  const target = proofBill;
                  setProofBill(null);
                  openPay(target);
                }}
              >
                Xác nhận thu tiền
              </Button>
            )}
            <Button onClick={() => setProofBill(null)}>Đóng</Button>
          </Space>
        }
      >
        {proofBill && (
          <Flex vertical gap={12}>
            <Descriptions bordered size="small" column={2}>
              <Descriptions.Item label="Căn hộ">{proofBill.apartmentCode}</Descriptions.Item>
              <Descriptions.Item label="Chủ hộ">{proofBill.ownerName || '-'}</Descriptions.Item>
              <Descriptions.Item label="Phải nộp">
                {proofBill.amountDue == null ? 'Tự nguyện' : formatMoney(proofBill.amountDue)}
              </Descriptions.Item>
              <Descriptions.Item label="Còn thiếu">{formatMoney(proofBill.remaining)}</Descriptions.Item>
              <Descriptions.Item label="Thời gian gửi" span={2}>
                {proofBill.paymentProofUploadedAt ? formatDateTime(proofBill.paymentProofUploadedAt) : '-'}
              </Descriptions.Item>
            </Descriptions>
            <Flex justify="center" style={{ padding: 10, background: '#fafafa', borderRadius: 10 }}>
              <Image
                src={resolveImageUrl(proofBill.paymentProofUrl)}
                alt="Ảnh chứng từ chuyển khoản"
                style={{ maxHeight: 420, objectFit: 'contain', borderRadius: 8 }}
              />
            </Flex>
          </Flex>
        )}
      </Modal>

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
          <Form.Item
            name="amountPaid"
            label="Số tiền thực nộp (₫)"
            rules={[
              { required: true, message: 'Nhập số tiền' },
              {
                validator: (_, value) => {
                  if (value != null && paying && !voluntary && Number(value) > Number(paying.remaining)) {
                    return Promise.reject(
                      new Error(`Số tiền nộp không được vượt quá số còn thiếu (${formatMoney(paying.remaining)})`)
                    );
                  }
                  return Promise.resolve();
                },
              },
            ]}
          >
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
        title={`Hoàn tiền căn ${refunding?.apartmentCode || ''}`}
        open={refunding !== null}
        onOk={handleRefund}
        onCancel={() => setRefunding(null)}
        confirmLoading={saving}
        okText="Xác nhận đã hoàn"
        okButtonProps={{ danger: true }}
        cancelText="Hủy"
        forceRender
      >
        <Typography.Paragraph type="secondary">
          {refunding ? (
            <>
              Đã nộp <b>{formatMoney(refunding.amountPaid)}</b>. Nhập số tiền muốn hoàn (tối đa{' '}
              {formatMoney(refunding.amountPaid)}). Các lần nộp cũ vẫn được giữ.
            </>
          ) : (
            'Dùng khi thu nhầm. Các lần nộp cũ vẫn được giữ, hệ thống ghi thêm 1 dòng hoàn tiền.'
          )}
        </Typography.Paragraph>
        <Form form={refundForm} layout="vertical">
          <Form.Item
            name="amount"
            label="Số tiền hoàn (₫)"
            rules={[
              { required: true, message: 'Nhập số tiền' },
              {
                validator: (_, value) => {
                  if (value != null && refunding && Number(value) > Number(refunding.amountPaid)) {
                    return Promise.reject(
                      new Error(`Số tiền hoàn không được vượt quá số đã nộp (${formatMoney(refunding.amountPaid)})`)
                    );
                  }
                  return Promise.resolve();
                },
              },
            ]}
          >
            <InputNumber min={1} max={refunding ? Number(refunding.amountPaid) : undefined} {...moneyInputProps} />
          </Form.Item>
          <Form.Item
            name="reason"
            label="Lý do"
            rules={[{ required: true, whitespace: true, message: 'Nhập lý do hoàn tiền' }]}
          >
            <Input.TextArea rows={2} maxLength={200} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={`Lịch sử nộp tiền căn ${history?.bill.apartmentCode || ''}`}
        open={history !== null}
        onCancel={() => setHistory(null)}
        footer={
          <Space>
            {history && !history.bill.deletedAt && Number(history.bill.amountPaid) > 0 && (
              <Button danger onClick={() => openRefund(history.bill)}>
                Hoàn tiền
              </Button>
            )}
            <Button onClick={() => setHistory(null)}>Đóng</Button>
          </Space>
        }
        width={640}
      >
        <Table
          rowKey="id"
          size="small"
          pagination={false}
          dataSource={history?.payments || []}
          columns={[
            { title: 'Ngày nộp', dataIndex: 'paymentDate', render: formatDate },
            {
              title: 'Số tiền',
              dataIndex: 'amountPaid',
              align: 'right',
              // Số âm = hoàn tiền
              render: (value) => (Number(value) < 0 ? <Tag color="red">{formatMoney(value)}</Tag> : formatMoney(value)),
            },
            { title: 'Người thu', dataIndex: 'collectorName' },
            { title: 'Ghi chú', dataIndex: 'note' },
          ]}
        />
      </Modal>

      <Modal
        title={`Cập nhật số tiền hóa đơn căn ${editingAmount?.apartmentCode || ''}`}
        open={editingAmount !== null}
        onOk={handleSaveAmount}
        onCancel={() => setEditingAmount(null)}
        confirmLoading={saving}
        okText="Lưu số tiền"
        cancelText="Hủy"
        forceRender
      >
        <Typography.Paragraph type="secondary">
          Dùng để nhập số tiền thu hộ (Điện, Nước, Internet) theo thông báo từng căn hộ hoặc điều chỉnh hóa đơn.
        </Typography.Paragraph>
        <Form form={amountForm} layout="vertical">
          <Form.Item name="quantity" label="Số lượng (kWh / m³ / tháng)">
            <InputNumber min={0} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item
            name="amountDue"
            label="Số tiền phải nộp (₫)"
            rules={[{ required: true, message: 'Nhập số tiền phải nộp' }]}
          >
            <InputNumber min={editingAmount ? Number(editingAmount.amountPaid) : 0} {...moneyInputProps} />
          </Form.Item>
          <Form.Item name="note" label="Ghi chú (chỉ số cũ/mới, mã công tơ...)">
            <Input.TextArea rows={2} maxLength={500} placeholder="VD: Tiền điện tháng 12 (185 kWh)" />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={`Ảnh chứng từ chuyển khoản — Căn ${proofBill?.apartmentCode || ''}`}
        open={proofBill !== null}
        onCancel={() => setProofBill(null)}
        width={560}
        footer={
          <Space>
            {proofBill && !deleted && (voluntary || proofBill.status !== 'PAID') && (
              <Button
                type="primary"
                icon={<DollarOutlined />}
                onClick={() => {
                  const target = proofBill;
                  setProofBill(null);
                  openPay(target);
                }}
              >
                Xác nhận thu tiền
              </Button>
            )}
            <Button onClick={() => setProofBill(null)}>Đóng</Button>
          </Space>
        }
      >
        {proofBill && (
          <Flex vertical gap={12}>
            <Descriptions bordered size="small" column={2}>
              <Descriptions.Item label="Căn hộ">{proofBill.apartmentCode}</Descriptions.Item>
              <Descriptions.Item label="Chủ hộ">{proofBill.ownerName || '-'}</Descriptions.Item>
              <Descriptions.Item label="Phải nộp">
                {proofBill.amountDue == null ? 'Tự nguyện' : formatMoney(proofBill.amountDue)}
              </Descriptions.Item>
              <Descriptions.Item label="Còn thiếu">{formatMoney(proofBill.remaining)}</Descriptions.Item>
              <Descriptions.Item label="Thời gian gửi" span={2}>
                {proofBill.paymentProofUploadedAt ? formatDateTime(proofBill.paymentProofUploadedAt) : '-'}
              </Descriptions.Item>
            </Descriptions>
            <Flex justify="center" style={{ padding: 10, background: '#fafafa', borderRadius: 10 }}>
              <Image
                src={resolveImageUrl(proofBill.paymentProofUrl)}
                alt="Ảnh chứng từ chuyển khoản"
                style={{ maxHeight: 420, objectFit: 'contain', borderRadius: 8 }}
              />
            </Flex>
          </Flex>
        )}
      </Modal>

      <ReceiptModal bill={receiptBill} onClose={() => setReceiptBill(null)} />
    </Flex>
  );
}

export default FeePeriodDetail;
