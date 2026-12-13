import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  App,
  Avatar,
  Button,
  Card,
  DatePicker,
  Flex,
  Form,
  Input,
  Modal,
  Popconfirm,
  Select,
  Space,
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
  SearchOutlined,
} from '@ant-design/icons';
import dayjs from 'dayjs';
import axiosClient, { resolveImageUrl } from '../api/axiosClient';
import { formatDate } from '../utils/format';
import { validateForm } from '../utils/form';

export const RESIDENT_STATUS = {
  RESIDENT: { label: 'Thường trú', color: 'green' },
  TEMP_RESIDENT: { label: 'Tạm trú', color: 'blue' },
  TEMP_AWAY: { label: 'Tạm vắng', color: 'orange' },
};

const GENDER_OPTIONS = [
  { value: 'Nam', label: 'Nam' },
  { value: 'Nữ', label: 'Nữ' },
  { value: 'Khác', label: 'Khác' },
];

const RELATION_OPTIONS = ['Chủ hộ', 'Vợ', 'Chồng', 'Con', 'Bố', 'Mẹ', 'Anh/Chị/Em', 'Khách tạm trú'].map((r) => ({
  value: r,
  label: r,
}));

const STATUS_OPTIONS = Object.entries(RESIDENT_STATUS).map(([value, { label }]) => ({ value, label }));

/** Trang quản lý nhân khẩu, tạm trú / tạm vắng và xuất báo cáo Excel. */
function Residents() {
  const { message } = App.useApp();
  const [form] = Form.useForm();
  const watchedStatus = Form.useWatch('status', form);

  const [residents, setResidents] = useState([]);
  const [apartments, setApartments] = useState([]);
  const [loading, setLoading] = useState(false);
  const [exporting, setExporting] = useState(false);

  const [apartmentFilter, setApartmentFilter] = useState(null);
  const [statusFilter, setStatusFilter] = useState(null);
  const [keyword, setKeyword] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const loadApartments = useCallback(async () => {
    try {
      setApartments(await axiosClient.get('/admin/apartments'));
    } catch (err) {
      message.error(err.message);
    }
  }, [message]);

  const loadResidents = useCallback(async () => {
    setLoading(true);
    try {
      const params = {};
      if (apartmentFilter) params.apartmentId = apartmentFilter;
      if (statusFilter) params.status = statusFilter;
      setResidents(await axiosClient.get('/admin/residents', { params }));
    } catch (err) {
      message.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [apartmentFilter, statusFilter, message]);

  useEffect(() => {
    loadApartments();
  }, [loadApartments]);

  useEffect(() => {
    loadResidents();
  }, [loadResidents]);

  const filteredResidents = useMemo(() => {
    const q = keyword.trim().toLowerCase();
    if (!q) return residents;
    return residents.filter(
      (r) =>
        r.fullName?.toLowerCase().includes(q) ||
        r.idCard?.toLowerCase().includes(q) ||
        r.apartmentCode?.toLowerCase().includes(q) ||
        r.relation?.toLowerCase().includes(q)
    );
  }, [residents, keyword]);

  const openCreate = () => {
    setEditing(null);
    form.resetFields();
    form.setFieldsValue({
      apartmentId: apartmentFilter ?? undefined,
      status: 'RESIDENT',
      gender: 'Nam',
    });
    setModalOpen(true);
  };

  const openEdit = (record) => {
    setEditing(record);
    form.resetFields();
    form.setFieldsValue({
      apartmentId: record.apartmentId,
      fullName: record.fullName,
      gender: record.gender || undefined,
      dob: record.dob ? dayjs(record.dob) : null,
      idCard: record.idCard || '',
      relation: record.relation,
      status: record.status || 'RESIDENT',
      tempRange:
        record.tempStartDate && record.tempEndDate
          ? [dayjs(record.tempStartDate), dayjs(record.tempEndDate)]
          : record.tempStartDate
          ? [dayjs(record.tempStartDate), null]
          : null,
      tempNote: record.tempNote || '',
    });
    setModalOpen(true);
  };

  const handleSave = async () => {
    const values = await validateForm(form, message);
    if (!values) return;
    const payload = {
      apartmentId: values.apartmentId,
      fullName: values.fullName.trim(),
      gender: values.gender || null,
      dob: values.dob ? values.dob.format('YYYY-MM-DD') : null,
      idCard: values.idCard?.trim() || null,
      relation: values.relation.trim(),
      status: values.status || 'RESIDENT',
      tempStartDate: values.tempRange?.[0] ? values.tempRange[0].format('YYYY-MM-DD') : null,
      tempEndDate: values.tempRange?.[1] ? values.tempRange[1].format('YYYY-MM-DD') : null,
      tempNote: values.tempNote?.trim() || null,
    };

    setSubmitting(true);
    try {
      if (editing) {
        await axiosClient.put(`/admin/residents/${editing.id}`, payload);
        message.success('Đã cập nhật thông tin nhân khẩu');
      } else {
        await axiosClient.post('/admin/residents', payload);
        message.success('Đã thêm nhân khẩu mới');
      }
      setModalOpen(false);
      loadResidents();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id) => {
    try {
      await axiosClient.delete(`/admin/residents/${id}`);
      message.success('Đã xóa nhân khẩu');
      loadResidents();
    } catch (err) {
      message.error(err.message);
    }
  };

  const handleExport = async () => {
    setExporting(true);
    try {
      const params = {};
      if (apartmentFilter) params.apartmentId = apartmentFilter;
      if (statusFilter) params.status = statusFilter;
      const blob = await axiosClient.get('/admin/residents/export', { params, responseType: 'blob' });
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = statusFilter
        ? `bao-cao-nhan-khau-${statusFilter.toLowerCase()}.xlsx`
        : 'bao-cao-nhan-khau.xlsx';
      document.body.appendChild(link);
      link.click();
      link.remove();
      URL.revokeObjectURL(url);
    } catch (err) {
      message.error(err.message);
    } finally {
      setExporting(false);
    }
  };

  const apartmentOptions = apartments.map((a) => ({
    value: a.id,
    label: `${a.apartmentCode}${a.ownerName ? ` - ${a.ownerName}` : ''}`,
  }));

  const columns = [
    { title: 'Căn hộ', dataIndex: 'apartmentCode', width: 95 },
    {
      title: 'Họ tên',
      dataIndex: 'fullName',
      width: 210,
      render: (name, record) => {
        const initials = (name || '')
          .split(/\s+/)
          .filter(Boolean)
          .slice(-2)
          .map((p) => p[0]?.toUpperCase())
          .join('');
        const avatarSrc = resolveImageUrl(record.avatarUrl);
        return (
          <Flex align="center" gap={10}>
            <Avatar
              size={32}
              src={avatarSrc}
              style={{
                background: 'linear-gradient(135deg, #1677FF 0%, #0B2545 100%)',
                fontSize: 11.5,
                fontWeight: 600,
                flexShrink: 0,
              }}
            >
              {!avatarSrc ? initials : null}
            </Avatar>
            <Typography.Text strong style={{ color: 'var(--bm-text-primary)' }}>
              {name}
            </Typography.Text>
          </Flex>
        );
      },
    },
    { title: 'Giới tính', dataIndex: 'gender', width: 85 },
    { title: 'Ngày sinh', dataIndex: 'dob', width: 110, render: formatDate },
    { title: 'CCCD/CMND', dataIndex: 'idCard', width: 135 },
    { title: 'Quan hệ', dataIndex: 'relation', width: 115 },
    {
      title: 'Tình trạng',
      dataIndex: 'status',
      width: 115,
      render: (status) => {
        const meta = RESIDENT_STATUS[status] || { label: status, color: 'default' };
        return <Tag color={meta.color}>{meta.label}</Tag>;
      },
    },
    {
      title: 'Thời gian tạm trú / vắng',
      key: 'tempPeriod',
      width: 190,
      render: (_, r) => {
        if (r.status === 'RESIDENT') return '—';
        const range =
          r.tempStartDate || r.tempEndDate
            ? `${formatDate(r.tempStartDate) || '?'} – ${formatDate(r.tempEndDate) || '?'}`
            : 'Chưa ghi nhận';
        return (
          <div>
            <div>{range}</div>
            {r.tempNote && (
              <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                {r.tempNote}
              </Typography.Text>
            )}
          </div>
        );
      },
    },
    {
      title: 'Thao tác',
      key: 'actions',
      width: 140,
      render: (_, record) => (
        <Space size="small">
          <Button size="small" icon={<EditOutlined />} onClick={() => openEdit(record)}>
            Sửa
          </Button>
          <Popconfirm
            title="Xóa nhân khẩu này?"
            description="Số nhân khẩu của căn hộ sẽ tự động cập nhật lại."
            onConfirm={() => handleDelete(record.id)}
            okText="Xóa"
            cancelText="Hủy"
          >
            <Button size="small" danger icon={<DeleteOutlined />} />
          </Popconfirm>
        </Space>
      ),
    },
  ];

  const isTemporary = watchedStatus === 'TEMP_RESIDENT' || watchedStatus === 'TEMP_AWAY';

  return (
    <Card>
      <Flex justify="space-between" align="center" wrap gap="middle" style={{ marginBottom: 16 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Quản lý nhân khẩu &amp; Tạm trú / Tạm vắng
        </Typography.Title>
        <Flex gap="small" wrap>
          <Button icon={<FileExcelOutlined />} loading={exporting} onClick={handleExport}>
            Xuất báo cáo Excel
          </Button>
          <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
            Thêm nhân khẩu
          </Button>
        </Flex>
      </Flex>

      <Flex gap="small" wrap style={{ marginBottom: 16 }}>
        <Input
          allowClear
          prefix={<SearchOutlined />}
          placeholder="Tìm theo họ tên, CCCD, mã căn hộ..."
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
          style={{ width: 260 }}
        />
        <Select
          allowClear
          showSearch
          optionFilterProp="label"
          placeholder="Tất cả căn hộ"
          options={apartmentOptions}
          value={apartmentFilter}
          onChange={setApartmentFilter}
          style={{ width: 220 }}
        />
        <Select
          allowClear
          placeholder="Tất cả tình trạng"
          options={STATUS_OPTIONS}
          value={statusFilter}
          onChange={setStatusFilter}
          style={{ width: 170 }}
        />
        <Button icon={<ReloadOutlined />} onClick={loadResidents}>
          Tải lại
        </Button>
      </Flex>

      <Table
        rowKey="id"
        columns={columns}
        dataSource={filteredResidents}
        loading={loading}
        scroll={{ x: 1100 }}
        pagination={{ pageSize: 10, showTotal: (total) => `Tổng ${total} nhân khẩu` }}
      />

      <Modal
        title={editing ? 'Cập nhật nhân khẩu' : 'Thêm nhân khẩu mới'}
        open={modalOpen}
        onOk={handleSave}
        onCancel={() => setModalOpen(false)}
        confirmLoading={submitting}
        okText="Lưu"
        cancelText="Hủy"
        forceRender
      >
        <Form form={form} layout="vertical">
          <Form.Item name="apartmentId" label="Căn hộ" rules={[{ required: true, message: 'Chọn căn hộ' }]}>
            <Select showSearch optionFilterProp="label" options={apartmentOptions} placeholder="Chọn căn hộ" />
          </Form.Item>

          <Form.Item name="fullName" label="Họ và tên" rules={[{ required: true, message: 'Nhập họ tên' }]}>
            <Input placeholder="VD: Nguyễn Văn A" />
          </Form.Item>

          <Flex gap="middle">
            <Form.Item name="gender" label="Giới tính" style={{ flex: 1 }}>
              <Select allowClear options={GENDER_OPTIONS} placeholder="Chọn giới tính" />
            </Form.Item>
            <Form.Item name="dob" label="Ngày sinh" style={{ flex: 1 }}>
              <DatePicker format="DD/MM/YYYY" style={{ width: '100%' }} placeholder="Chọn ngày sinh" />
            </Form.Item>
          </Flex>

          <Flex gap="middle">
            <Form.Item
              name="idCard"
              label="Số CCCD/CMND"
              style={{ flex: 1 }}
              rules={[{ pattern: /^([0-9]{9}|[0-9]{12})?$/, message: 'CCCD/CMND gồm 9 hoặc 12 chữ số' }]}
            >
              <Input placeholder="9 hoặc 12 chữ số" maxLength={12} />
            </Form.Item>
            <Form.Item
              name="relation"
              label="Quan hệ với chủ hộ"
              style={{ flex: 1 }}
              rules={[{ required: true, message: 'Chọn hoặc nhập quan hệ' }]}
            >
              <Select options={RELATION_OPTIONS} placeholder="Chọn quan hệ" />
            </Form.Item>
          </Flex>

          <Form.Item name="status" label="Tình trạng cư trú" rules={[{ required: true, message: 'Chọn tình trạng' }]}>
            <Select options={STATUS_OPTIONS} />
          </Form.Item>

          {isTemporary && (
            <>
              <Form.Item name="tempRange" label="Thời gian tạm trú / tạm vắng">
                <DatePicker.RangePicker format="DD/MM/YYYY" style={{ width: '100%' }} />
              </Form.Item>
              <Form.Item name="tempNote" label="Lý do / Địa chỉ tạm trú hoặc tạm vắng">
                <Input.TextArea rows={2} placeholder="VD: Đi công tác TP.HCM / Người thân đến ở tạm..." />
              </Form.Item>
            </>
          )}
        </Form>
      </Modal>
    </Card>
  );
}

export default Residents;
