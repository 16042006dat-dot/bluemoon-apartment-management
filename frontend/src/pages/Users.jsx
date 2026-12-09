import { useCallback, useEffect, useState } from 'react';
import { App, Button, Card, Flex, Segmented, Switch, Table, Tag, Typography } from 'antd';
import { ReloadOutlined } from '@ant-design/icons';
import axiosClient from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';

/** [ADMIN] Danh sách tài khoản, duyệt tài khoản cư dân mới đăng ký và khóa / mở khóa. */
function Users() {
  const { message } = App.useApp();
  const { user: currentUser } = useAuth();
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(false);
  const [filter, setFilter] = useState('ALL');
  const [updatingId, setUpdatingId] = useState(null);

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
  }, [load]);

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
  const data = filter === 'PENDING' ? users.filter((u) => !u.enabled) : users;

  const columns = [
    { title: 'Tên đăng nhập', dataIndex: 'username' },
    { title: 'Họ tên', dataIndex: 'fullName' },
    { title: 'Email', dataIndex: 'email' },
    { title: 'Căn hộ', dataIndex: 'apartmentCode', render: (code) => code || '-' },
    {
      title: 'Vai trò',
      dataIndex: 'role',
      render: (role) => (role === 'ADMIN' ? <Tag color="blue">Quản trị viên</Tag> : <Tag color="green">Cư dân</Tag>),
    },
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
  ];

  return (
    <Card>
      <Flex justify="space-between" align="center" wrap gap="small" style={{ marginBottom: 16 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Tài khoản
        </Typography.Title>
        <Flex gap="small">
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
        </Flex>
      </Flex>
      <Table rowKey="id" columns={columns} dataSource={data} loading={loading} />
    </Card>
  );
}

export default Users;
