import { useCallback, useEffect, useMemo, useState } from 'react';
import { App, Button, Card, Flex, Form, Input, Modal, Select, Table, Tag, Typography } from 'antd';
import { CheckCircleOutlined, ReloadOutlined, SearchOutlined } from '@ant-design/icons';
import axiosClient from '../api/axiosClient';
import { formatDateTime } from '../utils/format';
import { validateForm } from '../utils/form';

export const FEEDBACK_CATEGORIES = {
  RESIDENT_INFO: { label: 'Thông tin nhân khẩu', color: 'blue' },
  BILLING: { label: 'Hóa đơn & Thu phí', color: 'gold' },
  VEHICLE: { label: 'Phương tiện gửi xe', color: 'purple' },
  OTHER: { label: 'Khác', color: 'default' },
};

export const FEEDBACK_STATUS = {
  PENDING: { label: 'Chờ xử lý', color: 'orange' },
  RESOLVED: { label: 'Đã xử lý', color: 'green' },
};

/** [ADMIN] Quản lý và phản hồi yêu cầu báo sai thông tin / phản ánh của cư dân. */
function Feedbacks() {
  const { message } = App.useApp();
  const [form] = Form.useForm();

  const [items, setItems] = useState([]);
  const [statusFilter, setStatusFilter] = useState(null);
  const [keyword, setKeyword] = useState('');
  const [loading, setLoading] = useState(false);
  const [resolving, setResolving] = useState(null);
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const params = statusFilter ? { status: statusFilter } : {};
      setItems(await axiosClient.get('/admin/feedbacks', { params }));
    } catch (err) {
      message.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [statusFilter, message]);

  useEffect(() => {
    load();
  }, [load]);

  const filtered = useMemo(() => {
    const q = keyword.trim().toLowerCase();
    if (!q) return items;
    return items.filter(
      (f) =>
        f.apartmentCode?.toLowerCase().includes(q) ||
        f.username?.toLowerCase().includes(q) ||
        f.title?.toLowerCase().includes(q) ||
        f.content?.toLowerCase().includes(q)
    );
  }, [items, keyword]);

  const openResolve = (record) => {
    form.resetFields();
    form.setFieldsValue({ adminReply: record.adminReply || '' });
    setResolving(record);
  };

  const handleResolve = async () => {
    const values = await validateForm(form, message);
    if (!values) return;
    setSaving(true);
    try {
      await axiosClient.put(`/admin/feedbacks/${resolving.id}/resolve`, values);
      message.success('Đã gửi phản hồi và đánh dấu hoàn thành');
      setResolving(null);
      load();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const columns = [
    { title: 'Thời gian', dataIndex: 'createdAt', width: 150, render: formatDateTime },
    { title: 'Căn hộ', dataIndex: 'apartmentCode', width: 95 },
    { title: 'Tài khoản', dataIndex: 'username', width: 120 },
    {
      title: 'Phân loại',
      dataIndex: 'category',
      width: 155,
      render: (cat) => {
        const meta = FEEDBACK_CATEGORIES[cat] || { label: cat, color: 'default' };
        return <Tag color={meta.color}>{meta.label}</Tag>;
      },
    },
    {
      title: 'Nội dung phản ánh',
      key: 'content',
      render: (_, r) => (
        <div>
          <Typography.Text strong>{r.title}</Typography.Text>
          <div style={{ color: '#5C677D', fontSize: 13 }}>{r.content}</div>
          {r.adminReply && (
            <div style={{ marginTop: 4, fontSize: 12.5, color: '#15803D' }}>
              <b>Phản hồi BQT ({r.resolvedBy}):</b> {r.adminReply}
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
    {
      title: 'Thao tác',
      key: 'actions',
      width: 130,
      render: (_, record) => (
        <Button
          size="small"
          type={record.status === 'PENDING' ? 'primary' : 'default'}
          icon={<CheckCircleOutlined />}
          onClick={() => openResolve(record)}
        >
          {record.status === 'PENDING' ? 'Xử lý' : 'Cập nhật'}
        </Button>
      ),
    },
  ];

  return (
    <Card>
      <Flex justify="space-between" align="center" wrap gap="middle" style={{ marginBottom: 16 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Phản ánh &amp; Yêu cầu chỉnh sửa từ cư dân
        </Typography.Title>
        <Flex gap="small" wrap>
          <Input
            allowClear
            prefix={<SearchOutlined />}
            placeholder="Tìm căn hộ, tiêu đề, nội dung..."
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            style={{ width: 240 }}
          />
          <Select
            allowClear
            placeholder="Tất cả trạng thái"
            options={Object.entries(FEEDBACK_STATUS).map(([value, { label }]) => ({ value, label }))}
            value={statusFilter}
            onChange={setStatusFilter}
            style={{ width: 170 }}
          />
          <Button icon={<ReloadOutlined />} onClick={load}>
            Tải lại
          </Button>
        </Flex>
      </Flex>

      <Table
        rowKey="id"
        columns={columns}
        dataSource={filtered}
        loading={loading}
        scroll={{ x: 960 }}
        pagination={{ pageSize: 10, showTotal: (total) => `Tổng ${total} phản ánh` }}
      />

      <Modal
        title={resolving ? `Phản hồi căn hộ ${resolving.apartmentCode}` : 'Phản hồi cư dân'}
        open={resolving !== null}
        onOk={handleResolve}
        onCancel={() => setResolving(null)}
        confirmLoading={saving}
        okText="Gửi phản hồi & Đánh dấu đã xử lý"
        cancelText="Hủy"
        forceRender
      >
        {resolving && (
          <div style={{ marginBottom: 14, padding: 12, borderRadius: 10, background: '#FDF8EE' }}>
            <Typography.Text strong>{resolving.title}</Typography.Text>
            <div style={{ marginTop: 4, color: '#5C677D' }}>{resolving.content}</div>
          </div>
        )}
        <Form form={form} layout="vertical">
          <Form.Item
            name="adminReply"
            label="Nội dung phản hồi cho cư dân"
            rules={[{ required: true, whitespace: true, message: 'Nhập nội dung phản hồi' }]}
          >
            <Input.TextArea rows={3} maxLength={500} placeholder="VD: Ban quản trị đã cập nhật lại thông tin nhân khẩu..." />
          </Form.Item>
        </Form>
      </Modal>
    </Card>
  );
}

export default Feedbacks;
