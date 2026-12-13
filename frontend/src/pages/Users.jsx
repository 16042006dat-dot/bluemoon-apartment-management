import { useCallback, useEffect, useMemo, useState } from 'react';
import { App, Button, Card, Flex, Form, Input, Modal, Segmented, Select, Space, Switch, Table, Typography } from 'antd';
import { EditOutlined, KeyOutlined, PlusOutlined, ReloadOutlined } from '@ant-design/icons';
import axiosClient from '../api/axiosClient';
import UserPasswordModal from '../components/UserPasswordModal';
import { useAuth } from '../context/AuthContext';
import { PASSWORD_RULES, ROLES, renderTag, toOptions } from '../utils/constants';
import { validateForm } from '../utils/form';

/** [ADMIN] Tài khoản: tạo, sửa, duyệt cư dân mới đăng ký, khóa / mở khóa. Cư dân tự lấy lại mật khẩu qua email. */
function Users() {
  const { message } = App.useApp();
  const { user: currentUser } = useAuth();
  const [form] = Form.useForm();
  const role = Form.useWatch('role', form);

  const [users, setUsers] = useState([]);
  const [apartments, setApartments] = useState([]);
  const [loading, setLoading] = useState(false);
  const [filter, setFilter] = useState('ALL');
  const [keyword, setKeyword] = useState('');
  const [updatingId, setUpdatingId] = useState(null);
  const [editing, setEditing] = useState(null); // null = đóng, {} = thêm mới, record = sửa
  const [saving, setSaving] = useState(false);
  const [passwordUser, setPasswordUser] = useState(null); // tài khoản kế toán đang đặt lại mật khẩu

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setUsers(await axiosClient.get('/admin/users'));
    } catch (err) {
      message.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [message]);

  useEffect(() => {
    load();
    axiosClient
      .get('/admin/apartments')
      .then(setApartments)
      .catch((err) => message.error(err.message));
  }, [load, message]);

  const apartmentOptions = useMemo(
    () => apartments.map((a) => ({ value: a.id, label: `${a.apartmentCode}${a.ownerName ? ` - ${a.ownerName}` : ''}` })),
    [apartments]
  );

  const isNew = !editing?.id;

  const openForm = (record) => {
    form.resetFields();
    form.setFieldsValue(record || { role: 'USER' });
    setEditing(record || {});
  };

  const handleSave = async () => {
    const values = await validateForm(form, message);
    if (!values) return;
    setSaving(true);
    try {
      if (isNew) {
        await axiosClient.post('/admin/users', values);
        message.success('Đã tạo tài khoản');
      } else {
        const { fullName, email, apartmentId } = values;
        await axiosClient.put(`/admin/users/${editing.id}`, { fullName, email, apartmentId });
        message.success('Đã cập nhật tài khoản');
      }
      setEditing(null);
      load();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const toggleEnabled = async (record, enabled) => {
    setUpdatingId(record.id);
    try {
      const updated = await axiosClient.put(`/admin/users/${record.id}/enabled`, { enabled });
      setUsers((list) => list.map((u) => (u.id === updated.id ? updated : u)));
      message.success(enabled ? `Đã kích hoạt ${updated.username}` : `Đã khóa ${updated.username}`);
    } catch (err) {
      message.error(err.message);
    } finally {
      setUpdatingId(null);
    }
  };

  const pendingCount = users.filter((u) => !u.enabled).length;
  const search = keyword.trim().toLowerCase();
  const data = users.filter(
    (u) =>
      (filter !== 'PENDING' || !u.enabled) &&
      (!search ||
        [u.username, u.fullName, u.email, u.apartmentCode].some((value) => value?.toLowerCase().includes(search)))
  );

  const columns = [
    { title: 'Tên đăng nhập', dataIndex: 'username' },
    { title: 'Họ tên', dataIndex: 'fullName' },
    { title: 'Email', dataIndex: 'email' },
    { title: 'Căn hộ', dataIndex: 'apartmentCode', render: (code) => code || '-' },
    { title: 'Vai trò', dataIndex: 'role', render: renderTag(ROLES) },
    {
      title: 'Hoạt động',
      dataIndex: 'enabled',
      render: (enabled, record) => (
        <Switch
          checked={enabled}
          loading={updatingId === record.id}
          disabled={record.username === currentUser?.username}
          checkedChildren="Bật"
          unCheckedChildren="Khóa"
          onChange={(checked) => toggleEnabled(record, checked)}
        />
      ),
    },
    {
      title: 'Thao tác',
      key: 'actions',
      render: (_, record) => (
        <Space>
          <Button size="small" aria-label="Sửa" icon={<EditOutlined />} onClick={() => openForm(record)} />
          {record.role === 'ACCOUNTANT' && (
            <Button size="small" icon={<KeyOutlined />} onClick={() => setPasswordUser(record)}>
              Đặt lại mật khẩu
            </Button>
          )}
        </Space>
      ),
    },
  ];

  return (
    <Card>
      <Flex justify="space-between" align="center" wrap gap="small" style={{ marginBottom: 16 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Tài khoản
        </Typography.Title>
        <Flex gap="small" wrap>
          <Input.Search
            allowClear
            placeholder="Tìm tên, email, căn hộ"
            onChange={(e) => setKeyword(e.target.value)}
            style={{ width: 220 }}
          />
          <Segmented
            value={filter}
            onChange={setFilter}
            options={[
              { label: 'Tất cả', value: 'ALL' },
              { label: `Chờ duyệt / bị khóa (${pendingCount})`, value: 'PENDING' },
            ]}
          />
          <Button icon={<ReloadOutlined />} onClick={load}>
            Tải lại
          </Button>
          <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm(null)}>
            Thêm tài khoản
          </Button>
        </Flex>
      </Flex>
      <Table rowKey="id" columns={columns} dataSource={data} loading={loading} scroll={{ x: 1000 }} />

      <Modal
        title={isNew ? 'Thêm tài khoản' : `Sửa tài khoản ${editing.username}`}
        open={editing !== null}
        onOk={handleSave}
        onCancel={() => setEditing(null)}
        confirmLoading={saving}
        okText="Lưu"
        cancelText="Hủy"
        forceRender
      >
        <Form form={form} layout="vertical">
          <Form.Item name="role" label="Vai trò">
            <Select options={toOptions(ROLES)} disabled={!isNew} />
          </Form.Item>
          {isNew && (
            <>
              <Form.Item
                name="username"
                label="Tên đăng nhập"
                rules={[
                  { required: true, message: 'Nhập tên đăng nhập' },
                  { pattern: /^[a-zA-Z0-9._]{3,50}$/, message: '3-50 ký tự: chữ không dấu, số, dấu chấm, gạch dưới' },
                ]}
              >
                <Input autoComplete="off" />
              </Form.Item>
              <Form.Item name="password" label="Mật khẩu" rules={PASSWORD_RULES}>
                <Input.Password autoComplete="new-password" />
              </Form.Item>
            </>
          )}
          <Form.Item name="fullName" label="Họ tên">
            <Input maxLength={100} />
          </Form.Item>
          <Form.Item name="email" label="Email" rules={[{ type: 'email', message: 'Email không hợp lệ' }]}>
            <Input maxLength={100} />
          </Form.Item>
          {role === 'USER' && (
            <Form.Item name="apartmentId" label="Căn hộ" rules={[{ required: true, message: 'Chọn căn hộ' }]}>
              <Select showSearch optionFilterProp="label" options={apartmentOptions} />
            </Form.Item>
          )}
        </Form>
      </Modal>

      <UserPasswordModal user={passwordUser} onClose={() => setPasswordUser(null)} />
    </Card>
  );
}

export default Users;
