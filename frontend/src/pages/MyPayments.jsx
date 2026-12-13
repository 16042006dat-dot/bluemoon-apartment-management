import { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Alert,
  App,
  Button,
  Card,
  Col,
  Flex,
  Form,
  Input,
  Modal,
  Row,
  Select,
  Skeleton,
  Space,
  Statistic,
  Table,
  Tag,
  Typography,
} from 'antd';
import { HistoryOutlined, MessageOutlined, PlusOutlined, PrinterOutlined, QrcodeOutlined, SearchOutlined } from '@ant-design/icons';
import { Sparkles } from 'lucide-react';
import axiosClient from '../api/axiosClient';
import DynamicSkyBannerBackdrop from '../components/DynamicSkyBannerBackdrop';
import MoonOrbit3D from '../components/MoonOrbit3D';
import ReceiptModal from '../components/ReceiptModal';
import VietQrModal from '../components/VietQrModal';
import { formatDate, formatDateTime, formatMoney } from '../utils/format';
import { validateForm } from '../utils/form';
import { BILL_STATUS, RESIDENT_STATUS, VEHICLE_TYPES, renderTag, toOptions } from '../utils/constants';
import { FEEDBACK_CATEGORIES, FEEDBACK_STATUS } from './Feedbacks';

/**
 * Trang thông tin căn hộ dành cho cư dân:
 * xem hóa đơn, thanh toán QR, lịch sử giao dịch, nhân khẩu, phương tiện và gửi phản ánh tới BQT.
 */
function MyPayments({ section = 'bills' }) {
  const { message } = App.useApp();
  const navigate = useNavigate();
  const [feedbackForm] = Form.useForm();

  const [apartment, setApartment] = useState(null);
  const [bills, setBills] = useState([]);
  const [vehicles, setVehicles] = useState([]);
  const [feedbacks, setFeedbacks] = useState([]);

  const [billStatus, setBillStatus] = useState(undefined);
  const [billKeyword, setBillKeyword] = useState('');

  const [receiptRecord, setReceiptRecord] = useState(null);
  const [qrBill, setQrBill] = useState(null);
  const [billHistory, setBillHistory] = useState(null);
  const [feedbackModalOpen, setFeedbackModalOpen] = useState(false);
  const [submittingFeedback, setSubmittingFeedback] = useState(false);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const loadAll = useCallback(() => {
    setLoading(true);
    Promise.all([
      axiosClient.get('/user/my-apartment'),
      axiosClient.get('/user/my-bills'),
      axiosClient.get('/user/my-vehicles'),
      axiosClient.get('/user/my-feedbacks'),
    ])
      .then(([apt, list, vehicleList, feedbackList]) => {
        setApartment(apt);
        setBills(list);
        setVehicles(vehicleList);
        setFeedbacks(feedbackList);
      })
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const unpaidBills = useMemo(
    () => bills.filter((b) => b.amountDue !== null && b.status !== 'PAID'),
    [bills]
  );
  const unpaidTotal = useMemo(
    () => bills.reduce((sum, bill) => sum + Number(bill.remaining || 0), 0),
    [bills]
  );

  const visibleBills = useMemo(() => {
    const q = billKeyword.trim().toLowerCase();
    return bills.filter((b) => {
      if (billStatus && b.status !== billStatus) return false;
      if (!q) return true;
      return `${b.feeTypeName || ''} ${b.feePeriodName || ''}`.toLowerCase().includes(q);
    });
  }, [bills, billStatus, billKeyword]);

  const openBillHistory = async (bill) => {
    try {
      setBillHistory(await axiosClient.get(`/user/my-bills/${bill.id}`));
    } catch (err) {
      message.error(err.message);
    }
  };

  const handleCreateFeedback = async () => {
    const values = await validateForm(feedbackForm, message);
    if (!values) return;
    setSubmittingFeedback(true);
    try {
      await axiosClient.post('/user/my-feedbacks', values);
      message.success('Đã gửi phản ánh tới Ban quản trị');
      setFeedbackModalOpen(false);
      feedbackForm.resetFields();
      setFeedbacks(await axiosClient.get('/user/my-feedbacks'));
    } catch (err) {
      message.error(err.message);
    } finally {
      setSubmittingFeedback(false);
    }
  };

  const billColumns = [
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
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      render: (val, bill) => (
        <Space direction="vertical" size={2}>
          {renderTag(BILL_STATUS)(val)}
          {bill.paymentProofUrl && bill.status !== 'PAID' && <Tag color="blue">Đã gửi ảnh CK</Tag>}
        </Space>
      ),
    },
    {
      title: 'Ghi chú',
      dataIndex: 'note',
      width: 210,
      render: (note) => <div style={{ whiteSpace: 'pre-line' }}>{note}</div>,
    },
    {
      title: 'Thao tác',
      key: 'actions',
      width: 245,
      render: (_, bill) => (
        <Space size="small" wrap>
          {bill.status !== 'PAID' && (
            <Button size="small" type="primary" icon={<QrcodeOutlined />} onClick={() => setQrBill(bill)}>
              {bill.paymentProofUrl ? 'Xem / Đổi ảnh CK' : 'Thanh toán QR'}
            </Button>
          )}
          <Button size="small" icon={<HistoryOutlined />} onClick={() => openBillHistory(bill)}>
            Lịch sử
          </Button>
          {Number(bill.amountPaid) > 0 && (
            <Button size="small" icon={<PrinterOutlined />} onClick={() => setReceiptRecord(bill)}>
              Biên lai
            </Button>
          )}
        </Space>
      ),
    },
  ];

  if (error) {
    return <Alert type="warning" showIcon title={error} />;
  }

  const activeVehicleCount = vehicles.filter((v) => v.active).length;

  return (
    <Flex vertical gap={20}>
      {/* Banner thông tin căn hộ (chỉ hiện ở trang Tổng quan căn hộ) */}
      {section === 'overview' && (
        <>
          <div className="bm-welcome-banner">
            <DynamicSkyBannerBackdrop />
            {loading ? (
              <Skeleton active paragraph={{ rows: 2 }} />
            ) : (
              <Flex justify="space-between" align="center" wrap gap={20} style={{ position: 'relative', zIndex: 2 }}>
                <div>
                  <div className="bm-welcome-pill">
                    <Sparkles size={13} color="#E5C158" />
                    <span>BLUEMOON RESIDENCE</span>
                  </div>
                  <Typography.Title level={2} className="bm-welcome-title">
                    Căn hộ {apartment?.apartmentCode || '—'}
                  </Typography.Title>
                  <Flex gap={28} wrap style={{ marginTop: 12 }}>
                    <div>
                      <Typography.Text style={{ color: 'rgba(226, 232, 240, 0.78)', fontSize: 12, display: 'block' }}>
                        Tầng
                      </Typography.Text>
                      <Typography.Text strong style={{ color: '#FFFFFF', fontSize: 16 }}>
                        Tầng {apartment?.floor ?? '—'}
                      </Typography.Text>
                    </div>
                    <div>
                      <Typography.Text style={{ color: 'rgba(226, 232, 240, 0.78)', fontSize: 12, display: 'block' }}>
                        Diện tích
                      </Typography.Text>
                      <Typography.Text strong style={{ color: '#FFFFFF', fontSize: 16 }}>
                        {apartment?.area ?? '—'} m²
                      </Typography.Text>
                    </div>
                    <div>
                      <Typography.Text style={{ color: 'rgba(226, 232, 240, 0.78)', fontSize: 12, display: 'block' }}>
                        Còn phải đóng ({unpaidBills.length} hóa đơn)
                      </Typography.Text>
                      <Typography.Text strong style={{ color: unpaidTotal > 0 ? '#FCA5A5' : '#86EFAC', fontSize: 16 }}>
                        {formatMoney(unpaidTotal)}
                      </Typography.Text>
                    </div>
                  </Flex>
                  <div style={{ marginTop: 16 }}>
                    <Button
                      icon={<MessageOutlined />}
                      onClick={() => {
                        feedbackForm.resetFields();
                        feedbackForm.setFieldsValue({ category: 'RESIDENT_INFO' });
                        setFeedbackModalOpen(true);
                      }}
                      style={{
                        background: 'rgba(6, 17, 33, 0.42)',
                        borderColor: 'rgba(243, 229, 171, 0.55)',
                        color: '#F3E5AB',
                        backdropFilter: 'blur(6px)',
                      }}
                    >
                      Báo sai thông tin / Gửi phản ánh
                    </Button>
                  </div>
                </div>
                <MoonOrbit3D size={155} interactive={false} />
              </Flex>
            )}
          </div>

          <Row gutter={[16, 16]}>
            <Col xs={24} sm={12} lg={6}>
              <Card hoverable onClick={() => navigate('/my-payments')}>
                <Statistic
                  title="Hóa đơn chưa đóng"
                  value={unpaidBills.length}
                  suffix={`/ ${bills.length}`}
                  valueStyle={{ color: unpaidBills.length > 0 ? '#DC2626' : '#15803D' }}
                />
              </Card>
            </Col>
            <Col xs={24} sm={12} lg={6}>
              <Card hoverable onClick={() => navigate('/my-residents')}>
                <Statistic title="Nhân khẩu trong hộ" value={apartment?.numberOfMembers ?? 0} suffix="người" />
              </Card>
            </Col>
            <Col xs={24} sm={12} lg={6}>
              <Card hoverable onClick={() => navigate('/my-vehicles')}>
                <Statistic title="Xe đang gửi" value={activeVehicleCount} suffix="xe" />
              </Card>
            </Col>
            <Col xs={24} sm={12} lg={6}>
              <Card hoverable onClick={() => navigate('/my-feedbacks')}>
                <Statistic title="Phản ánh đã gửi" value={feedbacks.length} suffix="yêu cầu" />
              </Card>
            </Col>
          </Row>
        </>
      )}

      {/* Cảnh báo công nợ */}
      {(section === 'overview' || section === 'bills') && !loading && unpaidBills.length > 0 && (
        <Alert
          type="warning"
          showIcon
          title={`Căn hộ hiện còn ${unpaidBills.length} hóa đơn chưa hoàn tất thanh toán (tổng còn thiếu ${formatMoney(unpaidTotal)}).`}
          action={
            <Button
              size="small"
              type="primary"
              onClick={() => {
                if (section === 'overview') {
                  navigate('/my-payments');
                } else {
                  setBillStatus('UNPAID');
                }
              }}
            >
              Xem hóa đơn chưa đóng
            </Button>
          }
        />
      )}

      {/* Hóa đơn của tôi */}
      {section === 'bills' && (
        <Card
          title="Hóa đơn & Thanh toán"
          extra={
            <Flex gap="small" wrap>
              <Input
                allowClear
                size="small"
                prefix={<SearchOutlined />}
                placeholder="Tìm loại phí, đợt thu..."
                value={billKeyword}
                onChange={(e) => setBillKeyword(e.target.value)}
                style={{ width: 200 }}
              />
              <Select
                allowClear
                size="small"
                placeholder="Tất cả trạng thái"
                options={toOptions(BILL_STATUS)}
                value={billStatus}
                onChange={setBillStatus}
                style={{ width: 160 }}
              />
            </Flex>
          }
        >
          <Table
            rowKey="id"
            columns={billColumns}
            dataSource={visibleBills}
            loading={loading}
            pagination={{ pageSize: 10 }}
            scroll={{ x: 1020 }}
          />
        </Card>
      )}

      {/* Nhân khẩu đầy đủ thông tin */}
      {section === 'residents' && (
        <Card title={`Nhân khẩu trong hộ (${apartment?.numberOfMembers ?? 0})`}>
          <Table
            rowKey="id"
            size="small"
            loading={loading}
            dataSource={apartment?.residents || []}
            pagination={false}
            scroll={{ x: 820 }}
            columns={[
              { title: 'Họ tên', dataIndex: 'fullName' },
              { title: 'Giới tính', dataIndex: 'gender', width: 90, render: (v) => v || '—' },
              { title: 'Ngày sinh', dataIndex: 'dob', width: 115, render: (v) => formatDate(v) || '—' },
              { title: 'CCCD/CMND', dataIndex: 'idCard', width: 140, render: (v) => v || '—' },
              { title: 'Quan hệ', dataIndex: 'relation', width: 115 },
              { title: 'Tình trạng', dataIndex: 'status', width: 120, render: renderTag(RESIDENT_STATUS) },
              {
                title: 'Tạm trú / Tạm vắng',
                key: 'temp',
                render: (_, r) =>
                  r.status === 'RESIDENT'
                    ? '—'
                    : r.tempStartDate || r.tempEndDate
                    ? `${formatDate(r.tempStartDate) || '?'} – ${formatDate(r.tempEndDate) || '?'}`
                    : 'Đang áp dụng',
              },
            ]}
          />
        </Card>
      )}

      {/* Xe gửi */}
      {section === 'vehicles' && (
        <Card title="Phương tiện gửi xe">
          <Table
            rowKey="id"
            size="small"
            loading={loading}
            dataSource={vehicles}
            pagination={false}
            columns={[
              { title: 'Biển số', dataIndex: 'licensePlate' },
              { title: 'Loại xe', dataIndex: 'vehicleType', render: renderTag(VEHICLE_TYPES) },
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
      )}

      {/* Danh sách phản ánh và yêu cầu chỉnh sửa thông tin */}
      {section === 'feedbacks' && (
        <Card
          title="Phản ánh & Yêu cầu chỉnh sửa thông tin"
          extra={
            <Button
              size="small"
              type="primary"
              icon={<PlusOutlined />}
              onClick={() => {
                feedbackForm.resetFields();
                feedbackForm.setFieldsValue({ category: 'RESIDENT_INFO' });
                setFeedbackModalOpen(true);
              }}
            >
              Gửi yêu cầu mới
            </Button>
          }
        >
          <Table
            rowKey="id"
            size="small"
            loading={loading}
            dataSource={feedbacks}
            pagination={{ pageSize: 10, hideOnSinglePage: true }}
            columns={[
              { title: 'Ngày gửi', dataIndex: 'createdAt', width: 150, render: formatDateTime },
              {
                title: 'Phân loại',
                dataIndex: 'category',
                width: 150,
                render: (cat) => {
                  const meta = FEEDBACK_CATEGORIES[cat] || { label: cat, color: 'default' };
                  return <Tag color={meta.color}>{meta.label}</Tag>;
                },
              },
              {
                title: 'Nội dung',
                key: 'detail',
                render: (_, f) => (
                  <div>
                    <Typography.Text strong>{f.title}</Typography.Text>
                    <div style={{ color: '#5C677D', fontSize: 13 }}>{f.content}</div>
                    {f.adminReply && (
                      <div style={{ marginTop: 4, fontSize: 12.5, color: '#15803D' }}>
                        <b>Phản hồi Ban quản trị:</b> {f.adminReply}
                      </div>
                    )}
                  </div>
                ),
              },
              {
                title: 'Trạng thái',
                dataIndex: 'status',
                width: 115,
                render: (st) => {
                  const meta = FEEDBACK_STATUS[st] || { label: st, color: 'default' };
                  return <Tag color={meta.color}>{meta.label}</Tag>;
                },
              },
            ]}
          />
        </Card>
      )}

      {/* Modal Lịch sử nộp tiền của hóa đơn */}
      <Modal
        title={
          billHistory
            ? `Lịch sử nộp tiền — ${billHistory.bill.feeTypeName} (${billHistory.bill.feePeriodName})`
            : 'Lịch sử nộp tiền'
        }
        open={billHistory !== null}
        onCancel={() => setBillHistory(null)}
        footer={<Button onClick={() => setBillHistory(null)}>Đóng</Button>}
        width={640}
      >
        <Table
          rowKey="id"
          size="small"
          pagination={false}
          dataSource={billHistory?.payments || []}
          columns={[
            { title: 'Ngày nộp', dataIndex: 'paymentDate', render: formatDate },
            {
              title: 'Số tiền',
              dataIndex: 'amountPaid',
              align: 'right',
              render: (v) => (
                <Typography.Text type={Number(v) < 0 ? 'danger' : 'success'} strong>
                  {formatMoney(v)}
                </Typography.Text>
              ),
            },
            { title: 'Người thu', dataIndex: 'collectorName' },
            { title: 'Ghi chú', dataIndex: 'note' },
          ]}
        />
      </Modal>

      {/* Modal gửi phản ánh mới */}
      <Modal
        title="Gửi phản ánh / Báo sai thông tin"
        open={feedbackModalOpen}
        onOk={handleCreateFeedback}
        onCancel={() => setFeedbackModalOpen(false)}
        confirmLoading={submittingFeedback}
        okText="Gửi tới Ban quản trị"
        cancelText="Hủy"
        forceRender
      >
        <Form form={feedbackForm} layout="vertical">
          <Form.Item name="category" label="Phân loại" rules={[{ required: true }]}>
            <Select options={Object.entries(FEEDBACK_CATEGORIES).map(([value, { label }]) => ({ value, label }))} />
          </Form.Item>
          <Form.Item name="title" label="Tiêu đề" rules={[{ required: true, whitespace: true, message: 'Nhập tiêu đề' }]}>
            <Input maxLength={150} placeholder="VD: Đề nghị cập nhật ngày sinh nhân khẩu..." />
          </Form.Item>
          <Form.Item name="content" label="Nội dung chi tiết" rules={[{ required: true, whitespace: true, message: 'Nhập nội dung' }]}>
            <Input.TextArea rows={4} maxLength={1000} placeholder="Mô tả rõ thông tin cần điều chỉnh hoặc phản ánh..." />
          </Form.Item>
        </Form>
      </Modal>

      <ReceiptModal bill={receiptRecord} onClose={() => setReceiptRecord(null)} />
      <VietQrModal bill={qrBill} onClose={() => setQrBill(null)} onUploaded={loadAll} />
    </Flex>
  );
}

export default MyPayments;
