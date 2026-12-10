import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { App, Button, Card, Col, Flex, Progress, Row, Statistic, Table, Tag, Typography } from 'antd';
import {
  CarOutlined,
  DollarOutlined,
  HomeOutlined,
  ReloadOutlined,
  TeamOutlined,
} from '@ant-design/icons';
import axiosClient from '../api/axiosClient';
import { formatDateTime, formatMoney } from '../utils/format';

const percent = (part, total) => (Number(total) > 0 ? Math.round((Number(part) / Number(total)) * 100) : 0);

/**
 * Trang tổng quan hệ thống dành cho Ban quản trị (Dashboard KPI + Nhật ký gần đây).
 */
function Dashboard() {
  const { message } = App.useApp();
  const navigate = useNavigate();

  const [data, setData] = useState(null);
  const [recentLogs, setRecentLogs] = useState([]);
  const [loading, setLoading] = useState(false);

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    try {
      const [dashboardData, logs] = await Promise.all([
        axiosClient.get('/admin/statistics/dashboard'),
        axiosClient.get('/admin/activity-logs'),
      ]);
      setData(dashboardData);
      setRecentLogs(logs.slice(0, 6));
    } catch (err) {
      message.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [message]);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  const d = data || {};
  const ps = d.contributionSummary || {};
  const paidRatio = percent(ps.paidBills, ps.totalBills);
  const occupiedRatio = percent(d.occupiedApartments, d.totalApartments);

  return (
    <Flex vertical gap="middle">
      <Card>
        <Flex justify="space-between" align="center" wrap gap="middle">
          <div>
            <Typography.Title level={4} style={{ margin: 0 }}>
              Tổng quan chung cư BlueMoon
            </Typography.Title>
            <Typography.Text type="secondary">
              Theo dõi nhanh tình hình căn hộ, nhân khẩu, phương tiện và tiến độ thu phí
            </Typography.Text>
          </div>
          <Button icon={<ReloadOutlined />} onClick={loadDashboard} loading={loading}>
            Làm mới
          </Button>
        </Flex>
      </Card>

      <Row gutter={[16, 16]}>
        <Col xs={24} sm={12} lg={6}>
          <Card hoverable loading={loading} onClick={() => navigate('/apartments')}>
            <Statistic
              title="Căn hộ đang có người ở"
              value={d.occupiedApartments ?? 0}
              suffix={`/ ${d.totalApartments ?? 0}`}
              prefix={<HomeOutlined />}
            />
            <Progress percent={occupiedRatio} size="small" style={{ marginTop: 8 }} />
          </Card>
        </Col>

        <Col xs={24} sm={12} lg={6}>
          <Card hoverable loading={loading} onClick={() => navigate('/residents')}>
            <Statistic title="Tổng số nhân khẩu" value={d.totalResidents ?? 0} prefix={<TeamOutlined />} />
            <Flex gap={6} wrap style={{ marginTop: 8 }}>
              <Tag color="green">Thường trú: {d.permanentResidents ?? 0}</Tag>
              <Tag color="blue">Tạm trú: {d.tempResidents ?? 0}</Tag>
              <Tag color="orange">Tạm vắng: {d.tempAwayResidents ?? 0}</Tag>
            </Flex>
          </Card>
        </Col>

        <Col xs={24} sm={12} lg={6}>
          <Card hoverable loading={loading} onClick={() => navigate('/vehicles')}>
            <Statistic title="Phương tiện đang gửi" value={d.activeVehicles ?? 0} prefix={<CarOutlined />} />
            <Typography.Text type="secondary" style={{ display: 'block', marginTop: 8 }}>
              Xe máy &amp; ô tô đang hoạt động
            </Typography.Text>
          </Card>
        </Col>

        <Col xs={24} sm={12} lg={6}>
          <Card hoverable loading={loading} onClick={() => navigate('/fee-periods')}>
            <Statistic
              title="Số hộ còn nợ phí"
              value={ps.unpaidApartments ?? 0}
              prefix={<DollarOutlined />}
              styles={{ content: { color: (ps.unpaidApartments ?? 0) > 0 ? '#cf1322' : '#3f8600' } }}
            />
            <Typography.Text type="secondary" style={{ display: 'block', marginTop: 8 }}>
              Còn nợ: {formatMoney(ps.totalOutstanding)}
            </Typography.Text>
          </Card>
        </Col>
      </Row>

      <Row gutter={[16, 16]}>
        <Col xs={24} lg={10}>
          <Card
            title="Tiến độ thu phí toàn hệ thống"
            loading={loading}
            extra={
              <Button type="link" size="small" onClick={() => navigate('/statistics')}>
                Xem chi tiết
              </Button>
            }
          >
            <Flex vertical align="center" gap="middle">
              <Progress type="circle" percent={paidRatio} size={150} />
              <Flex justify="space-between" style={{ width: '100%' }}>
                <Typography.Text>Đã thu:</Typography.Text>
                <Typography.Text strong type="success">
                  {formatMoney(ps.totalCollected)}
                </Typography.Text>
              </Flex>
              <Flex justify="space-between" style={{ width: '100%' }}>
                <Typography.Text>Còn nợ:</Typography.Text>
                <Typography.Text strong type="danger">
                  {formatMoney(ps.totalOutstanding)}
                </Typography.Text>
              </Flex>
            </Flex>
          </Card>
        </Col>

        <Col xs={24} lg={14}>
          <Card
            title="Hoạt động gần đây"
            loading={loading}
            extra={
              <Button type="link" size="small" onClick={() => navigate('/activity-logs')}>
                Xem toàn bộ nhật ký
              </Button>
            }
          >
            <Table
              rowKey="id"
              size="small"
              pagination={false}
              dataSource={recentLogs}
              locale={{ emptyText: 'Chưa có nhật ký thao tác nào' }}
              columns={[
                { title: 'Thời gian', dataIndex: 'createdAt', width: 145, render: formatDateTime },
                { title: 'Tài khoản', dataIndex: 'username', width: 110 },
                { title: 'Hành động', dataIndex: 'action', width: 110, render: (a) => <Tag>{a}</Tag> },
                { title: 'Nội dung', dataIndex: 'description' },
              ]}
            />
          </Card>
        </Col>
      </Row>
    </Flex>
  );
}

export default Dashboard;
