import { useCallback, useEffect, useState } from 'react';
import { App, Button, Card, Flex, Select, Table, Tag, Typography } from 'antd';
import { ReloadOutlined } from '@ant-design/icons';
import axiosClient from '../api/axiosClient';
import { formatDateTime } from '../utils/format';

const TARGET_OPTIONS = [
  { value: 'RESIDENT', label: 'Nhân khẩu' },
  { value: 'PAYMENT', label: 'Thu phí' },
  { value: 'AUTH', label: 'Tài khoản / Xác thực' },
  { value: 'APARTMENT', label: 'Căn hộ' },
  { value: 'VEHICLE', label: 'Phương tiện' },
  { value: 'USER', label: 'Người dùng' },
];

const ACTION_COLORS = {
  CREATE: 'green',
  UPDATE: 'blue',
  DELETE: 'red',
  PAY: 'cyan',
  GENERATE: 'purple',
  CHANGE_PASSWORD: 'gold',
  RESET_PASSWORD: 'orange',
};

/**
 * Trang xem nhật ký thao tác hệ thống / Audit Log (NFR-005).
 */
function ActivityLogs() {
  const { message } = App.useApp();
  const [logs, setLogs] = useState([]);
  const [targetType, setTargetType] = useState(null);
  const [loading, setLoading] = useState(false);

  const loadLogs = useCallback(async () => {
    setLoading(true);
    try {
      const params = targetType ? { targetType } : {};
      setLogs(await axiosClient.get('/admin/activity-logs', { params }));
    } catch (err) {
      message.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [targetType, message]);

  useEffect(() => {
    loadLogs();
  }, [loadLogs]);

  const columns = [
    { title: 'Thời gian', dataIndex: 'createdAt', width: 160, render: formatDateTime },
    { title: 'Tài khoản', dataIndex: 'username', width: 130 },
    {
      title: 'Phân hệ',
      dataIndex: 'targetType',
      width: 120,
      render: (t) => <Tag color="geekblue">{t}</Tag>,
    },
    {
      title: 'Hành động',
      dataIndex: 'action',
      width: 145,
      render: (action) => <Tag color={ACTION_COLORS[action] || 'default'}>{action}</Tag>,
    },
    { title: 'Chi tiết thao tác', dataIndex: 'description' },
  ];

  return (
    <Card>
      <Flex justify="space-between" align="center" wrap gap="middle" style={{ marginBottom: 16 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Nhật ký thao tác hệ thống (Audit Log)
        </Typography.Title>
        <Flex gap="small">
          <Select
            allowClear
            placeholder="Tất cả phân hệ"
            options={TARGET_OPTIONS}
            value={targetType}
            onChange={setTargetType}
            style={{ width: 200 }}
          />
          <Button icon={<ReloadOutlined />} onClick={loadLogs}>
            Tải lại
          </Button>
        </Flex>
      </Flex>

      <Table
        rowKey="id"
        columns={columns}
        dataSource={logs}
        loading={loading}
        scroll={{ x: 800 }}
        pagination={{ pageSize: 15, showTotal: (total) => `Hiển thị ${total} nhật ký gần nhất` }}
      />
    </Card>
  );
}

export default ActivityLogs;
