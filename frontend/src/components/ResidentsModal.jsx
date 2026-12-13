import { useCallback, useEffect, useState } from 'react';
import { App, Button, DatePicker, Flex, Form, Input, Modal, Popconfirm, Select, Space, Table, Typography } from 'antd';
import { DeleteOutlined, EditOutlined, PlusOutlined } from '@ant-design/icons';
import dayjs from 'dayjs';
import axiosClient from '../api/axiosClient';
import { formatDate } from '../utils/format';
import { RESIDENT_STATUS, renderTag, toOptions } from '../utils/constants';
import { validateForm } from '../utils/form';

const RELATIONS = ['Chủ hộ', 'Vợ', 'Chồng', 'Con', 'Bố', 'Mẹ', 'Anh/Chị/Em', 'Người thuê', 'Khác'];
const GENDERS = ['Nam', 'Nữ', 'Khác'].map((v) => ({ value: v, label: v }));

/**
 * Chi tiết nhân khẩu của 1 căn hộ: xem, thêm, sửa, xóa (đồng bộ đủ giới tính & tạm trú/tạm vắng).
 */
function ResidentsModal({ apartmentId, open, onClose, onChanged }) {
  const { message } = App.useApp();
  const [form] = Form.useForm();
  const watchedStatus = Form.useWatch('status', form);
  const [apartment, setApartment] = useState(null);
  const [loading, setLoading] = useState(false);
  const [editing, setEditing] = useState(null);
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const detail = await axiosClient.get(`/admin/apartments/${apartmentId}`);
      setApartment(detail);
      return detail;
    } catch (err) {
      message.error(err.message);
      return null;
    } finally {
      setLoading(false);
    }
  }, [apartmentId, message]);

  useEffect(() => {
    if (open && apartmentId) {
      setApartment(null);
      load();
    }
  }, [open, apartmentId, load]);

  const reload = async () => {
    const detail = await load();
    if (detail) onChanged?.(detail);
  };

  const openForm = (record) => {
    form.resetFields();
    form.setFieldsValue(
      record
        ? {
            ...record,
            dob: record.dob ? dayjs(record.dob) : null,
            tempRange:
              record.tempStartDate && record.tempEndDate
                ? [dayjs(record.tempStartDate), dayjs(record.tempEndDate)]
                : record.tempStartDate
                ? [dayjs(record.tempStartDate), null]
                : null,
          }
        : { status: 'RESIDENT', gender: 'Nam', relation: apartment?.ownerName ? undefined : 'Chủ hộ' }
    );
    setEditing(record || {});
  };

  const handleSave = async () => {
    const values = await validateForm(form, message);
    if (!values) return;
    const { tempRange, ...rest } = values;
    const body = {
      ...rest,
      dob: values.dob ? values.dob.format('YYYY-MM-DD') : null,
      tempStartDate: tempRange?.[0] ? tempRange[0].format('YYYY-MM-DD') : null,
      tempEndDate: tempRange?.[1] ? tempRange[1].format('YYYY-MM-DD') : null,
      tempNote: values.tempNote?.trim() || null,
    };
    setSaving(true);
    try {
      if (editing.id) {
        await axiosClient.put(`/admin/residents/${editing.id}`, body);
        message.success('Đã cập nhật nhân khẩu');
      } else {
        await axiosClient.post('/admin/residents', { ...body, apartmentId });
        message.success('Đã thêm nhân khẩu');
      }
      setEditing(null);
      await reload();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id) => {
    try {
      await axiosClient.delete(`/admin/residents/${id}`);
      message.success('Đã xóa nhân khẩu');
      await reload();
    } catch (err) {
      message.error(err.message);
    }
  };

  const columns = [
    { title: 'Họ tên', dataIndex: 'fullName' },
    { title: 'Giới tính', dataIndex: 'gender', width: 85, render: (v) => v || '-' },
    { title: 'Quan hệ', dataIndex: 'relation' },
    { title: 'Ngày sinh', dataIndex: 'dob', render: formatDate },
    { title: 'CCCD/CMND', dataIndex: 'idCard', render: (value) => value || '-' },
    { title: 'Tình trạng', dataIndex: 'status', render: renderTag(RESIDENT_STATUS) },
    {
      title: 'Tạm trú / vắng',
      key: 'temp',
      render: (_, r) =>
        r.status === 'RESIDENT'
          ? '—'
          : r.tempStartDate || r.tempEndDate
          ? `${formatDate(r.tempStartDate) || '?'} – ${formatDate(r.tempEndDate) || '?'}`
          : 'Chưa ghi nhận',
    },
    {
      title: 'Thao tác',
      key: 'actions',
      width: 100,
      render: (_, record) => (
        <Space>
          <Button size="small" aria-label="Sửa" icon={<EditOutlined />} onClick={() => openForm(record)} />
          <Popconfirm
            title={`Xóa ${record.fullName} khỏi căn hộ?`}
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

  const isTemporary = watchedStatus === 'TEMP_RESIDENT' || watchedStatus === 'TEMP_AWAY';

  return (
    <Modal
      title={apartment ? `Nhân khẩu căn hộ ${apartment.apartmentCode}` : 'Nhân khẩu'}
      open={open}
      onCancel={onClose}
      footer={<Button onClick={onClose}>Đóng</Button>}
      width={940}
    >
      <Flex justify="space-between" align="center" wrap gap="small" style={{ marginBottom: 12 }}>
        <Typography.Text>
          Số nhân khẩu: <b>{apartment?.numberOfMembers ?? 0}</b>{' '}
          <Typography.Text type="secondary">(không tính người tạm vắng)</Typography.Text>
        </Typography.Text>
        <Button type="primary" icon={<PlusOutlined />} disabled={!apartment} onClick={() => openForm(null)}>
          Thêm nhân khẩu
        </Button>
      </Flex>
      <Table
        rowKey="id"
        size="small"
        columns={columns}
        dataSource={apartment?.residents || []}
        loading={loading}
        pagination={false}
        scroll={{ x: 780 }}
        locale={{ emptyText: 'Căn hộ chưa có nhân khẩu' }}
      />

      <Modal
        title={editing?.id ? 'Sửa nhân khẩu' : 'Thêm nhân khẩu'}
        open={editing !== null}
        onOk={handleSave}
        onCancel={() => setEditing(null)}
        confirmLoading={saving}
        okText="Lưu"
        cancelText="Hủy"
        forceRender
      >
        <Form form={form} layout="vertical">
          <Form.Item name="fullName" label="Họ tên" rules={[{ required: true, whitespace: true, message: 'Nhập họ tên' }]}>
            <Input maxLength={100} />
          </Form.Item>
          <Flex gap="middle">
            <Form.Item name="gender" label="Giới tính" style={{ flex: 1 }}>
              <Select allowClear options={GENDERS} placeholder="Chọn giới tính" />
            </Form.Item>
            <Form.Item name="relation" label="Quan hệ" rules={[{ required: true, message: 'Chọn quan hệ' }]} style={{ flex: 1 }}>
              <Select options={RELATIONS.map((value) => ({ value, label: value }))} />
            </Form.Item>
          </Flex>
          <Flex gap="middle">
            <Form.Item name="dob" label="Ngày sinh" style={{ flex: 1 }}>
              <DatePicker
                format="DD/MM/YYYY"
                style={{ width: '100%' }}
                disabledDate={(date) => !date.isBefore(dayjs(), 'day')}
              />
            </Form.Item>
            <Form.Item
              name="idCard"
              label="CCCD/CMND"
              rules={[{ pattern: /^(\d{9}|\d{12})$/, message: 'Gồm 9 hoặc 12 chữ số' }]}
              style={{ flex: 1 }}
            >
              <Input maxLength={12} />
            </Form.Item>
          </Flex>
          <Form.Item name="status" label="Tình trạng">
            <Select options={toOptions(RESIDENT_STATUS)} />
          </Form.Item>
          {isTemporary && (
            <>
              <Form.Item name="tempRange" label="Thời gian tạm trú / tạm vắng">
                <DatePicker.RangePicker format="DD/MM/YYYY" style={{ width: '100%' }} />
              </Form.Item>
              <Form.Item name="tempNote" label="Lý do / Địa chỉ tạm trú hoặc tạm vắng">
                <Input.TextArea rows={2} maxLength={255} />
              </Form.Item>
            </>
          )}
        </Form>
      </Modal>
    </Modal>
  );
}

export default ResidentsModal;
