import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import Chart from 'react-apexcharts';
import { App, Button, Card, Col, Flex, Row, Skeleton, Table, Tag, Typography } from 'antd';
import {
  AlertCircle,
  BarChart3,
  Building2,
  CalendarPlus,
  Car,
  Home,
  RefreshCw,
  Sparkles,
  UserPlus,
  Users,
} from 'lucide-react';
import axiosClient from '../api/axiosClient';
import BlueMoonEmpty from '../components/BlueMoonEmpty';
import CountUpNumber from '../components/CountUpNumber';
import MoonOrbit3D from '../components/MoonOrbit3D';
import { useAuth } from '../context/AuthContext';
import { formatDateTime, formatMoney } from '../utils/format';

const percent = (part, total) => (Number(total) > 0 ? Math.round((Number(part) / Number(total)) * 100) : 0);

const ACTION_COLORS = {
  CREATE: 'green',
  UPDATE: 'blue',
  DELETE: 'red',
  PAY: 'cyan',
  GENERATE: 'purple',
  CHANGE_PASSWORD: 'gold',
  RESET_PASSWORD: 'orange',
};

function getGreeting() {
  const hour = new Date().getHours();
  if (hour < 12) return 'Good morning';
  if (hour < 18) return 'Good afternoon';
  return 'Good evening';
}

/**
 * Trang tổng quan hệ thống BlueMoon (Premium SaaS Dashboard).
 * Hiển thị 100% số liệu thật từ Backend (/admin/statistics/dashboard và /admin/activity-logs).
 */
function Dashboard() {
  const { message } = App.useApp();
  const navigate = useNavigate();
  const { user } = useAuth();

  const [data, setData] = useState(null);
  const [recentLogs, setRecentLogs] = useState([]);
  const [loading, setLoading] = useState(true);

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    try {
      const [dashboardData, logs] = await Promise.all([
        axiosClient.get('/admin/statistics/dashboard'),
        axiosClient.get('/admin/activity-logs'),
      ]);
      setData(dashboardData);
      setRecentLogs(logs.slice(0, 10));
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
  const periods = ps.periods || [];
  const occupiedRatio = percent(d.occupiedApartments, d.totalApartments);
  const paidRatio = percent(ps.paidBills, ps.totalBills);

  const kpiCards = [
    {
      title: 'Tổng số căn hộ',
      value: d.totalApartments ?? 0,
      sub: `${d.emptyApartments ?? 0} căn đang trống`,
      icon: Building2,
      iconBg: 'linear-gradient(135deg, #E8F2FF 0%, #D4E7FF 100%)',
      iconColor: '#1677FF',
      path: '/apartments',
    },
    {
      title: 'Căn hộ đang ở',
      value: d.occupiedApartments ?? 0,
      sub: `Tỷ lệ lấp đầy ${occupiedRatio}%`,
      icon: Home,
      iconBg: 'linear-gradient(135deg, #E6F9FF 0%, #CFF2FF 100%)',
      iconColor: '#0284C7',
      path: '/apartments',
    },
    {
      title: 'Tổng số nhân khẩu',
      value: d.totalResidents ?? 0,
      sub: `${d.tempResidents ?? 0} tạm trú · ${d.tempAwayResidents ?? 0} tạm vắng`,
      icon: Users,
      iconBg: 'linear-gradient(135deg, #ECFDF3 0%, #D1FAE5 100%)',
      iconColor: '#16A34A',
      path: '/residents',
    },
    {
      title: 'Phương tiện đang gửi',
      value: d.activeVehicles ?? 0,
      sub: 'Xe máy & ô tô hoạt động',
      icon: Car,
      iconBg: 'linear-gradient(135deg, #EEF2FF 0%, #E0E7FF 100%)',
      iconColor: '#4F46E5',
      path: '/vehicles',
    },
    {
      title: 'Số hộ còn nợ phí',
      value: ps.unpaidApartments ?? 0,
      sub: `Còn nợ: ${formatMoney(ps.totalOutstanding)}`,
      icon: AlertCircle,
      iconBg: (ps.unpaidApartments ?? 0) > 0
        ? 'linear-gradient(135deg, #FEF2F2 0%, #FEE2E2 100%)'
        : 'linear-gradient(135deg, #ECFDF3 0%, #D1FAE5 100%)',
      iconColor: (ps.unpaidApartments ?? 0) > 0 ? '#EF4444' : '#16A34A',
      valueColor: (ps.unpaidApartments ?? 0) > 0 ? '#EF4444' : '#16A34A',
      path: '/fee-periods',
    },
  ];

  const quickActions = [
    { label: 'Thêm căn hộ', icon: Building2, path: '/apartments' },
    { label: 'Thêm nhân khẩu', icon: UserPlus, path: '/residents' },
    { label: 'Thêm phương tiện', icon: Car, path: '/vehicles' },
    { label: 'Tạo đợt thu', icon: CalendarPlus, path: '/fee-periods' },
    { label: 'Xem thống kê', icon: BarChart3, path: '/statistics' },
  ];

  // Chart 1: Tỷ lệ lấp đầy & Tiến độ thu phí (RadialBar)
  const radialOptions = {
    chart: { type: 'radialBar', fontFamily: "'Be Vietnam Pro', sans-serif", toolbar: { show: false } },
    colors: ['#1677FF', '#57D6FF'],
    plotOptions: {
      radialBar: {
        hollow: { size: '46%' },
        track: { background: '#EEF3F9' },
        dataLabels: {
          name: { fontSize: '13px', color: '#8190A5' },
          value: { fontSize: '20px', fontWeight: 700, color: '#172B4D' },
          total: {
            show: true,
            label: 'Thu phí',
            color: '#8190A5',
            formatter: () => `${paidRatio}%`,
          },
        },
      },
    },
    labels: ['Lấp đầy căn hộ', 'Tiến độ thu phí'],
    legend: { show: true, position: 'bottom', fontSize: '13px' },
  };

  // Chart 2: Phân bổ nhân khẩu theo loại cư trú (Donut)
  const residentSeries = [d.permanentResidents ?? 0, d.tempResidents ?? 0, d.tempAwayResidents ?? 0];
  const hasResidents = residentSeries.some((v) => v > 0);
  const residentDonutOptions = {
    chart: { type: 'donut', fontFamily: "'Be Vietnam Pro', sans-serif" },
    labels: ['Thường trú', 'Tạm trú', 'Tạm vắng'],
    colors: ['#1677FF', '#57D6FF', '#F59E0B'],
    stroke: { width: 2, colors: ['#FFFFFF'] },
    dataLabels: { enabled: false },
    plotOptions: {
      pie: {
        donut: {
          size: '68%',
          labels: {
            show: true,
            total: {
              show: true,
              label: 'Tổng nhân khẩu',
              color: '#8190A5',
              formatter: () => `${d.totalResidents ?? 0}`,
            },
          },
        },
      },
    },
    legend: { position: 'bottom', fontSize: '13px' },
  };

  // Chart 3: Tình hình thu phí theo đợt (Bar)
  const periodBarOptions = {
    chart: { type: 'bar', fontFamily: "'Be Vietnam Pro', sans-serif", toolbar: { show: false } },
    colors: ['#DCE8F5', '#1677FF'],
    plotOptions: { bar: { borderRadius: 6, columnWidth: '48%' } },
    dataLabels: { enabled: false },
    grid: { borderColor: '#EEF3F9', strokeDashArray: 4 },
    xaxis: {
      categories: periods.map((p) => `${p.feeTypeName} (${p.feePeriodName})`),
      labels: { style: { colors: '#8190A5', fontSize: '12px' } },
    },
    yaxis: {
      labels: {
        style: { colors: '#8190A5', fontSize: '12px' },
        formatter: (v) => (v >= 1_000_000 ? `${(v / 1_000_000).toFixed(1)}M` : `${Math.round(v / 1000)}k`),
      },
    },
    tooltip: { y: { formatter: (v) => formatMoney(v) } },
    legend: { position: 'top', horizontalAlign: 'right' },
  };

  const periodBarSeries = [
    { name: 'Phải thu', data: periods.map((p) => Number(p.totalDue || 0)) },
    { name: 'Đã thu', data: periods.map((p) => Number(p.totalCollected || 0)) },
  ];

  return (
    <Flex vertical gap={20}>
      {/* Luxury Welcome Banner */}
      <div className="bm-welcome-banner">
        <Flex justify="space-between" align="center" wrap gap={20} style={{ position: 'relative', zIndex: 2 }}>
          <div style={{ maxWidth: 620 }}>
            <div className="bm-welcome-pill">
              <Sparkles size={13} color="#57D6FF" />
              <span>Smart Living – Better Management</span>
            </div>
            <Typography.Title level={2} style={{ color: '#FFFFFF', margin: '4px 0 8px', letterSpacing: '-0.02em' }}>
              {getGreeting()}, {user?.fullName || user?.username || 'Admin'}!
            </Typography.Title>
            <Typography.Text style={{ color: 'rgba(220, 232, 245, 0.84)', fontSize: 14.5 }}>
              Chào mừng đến với hệ thống quản lý chung cư BlueMoon. Theo dõi toàn diện căn hộ, cư dân, phương tiện và
              tiến độ tài chính trong một giao diện duy nhất.
            </Typography.Text>
            <Flex gap={10} style={{ marginTop: 18 }} wrap>
              <Button type="primary" onClick={() => navigate('/fee-periods')}>
                Quản lý đợt thu
              </Button>
              <Button
                icon={<RefreshCw size={14} />}
                loading={loading}
                onClick={loadDashboard}
                style={{
                  background: 'rgba(255, 255, 255, 0.1)',
                  borderColor: 'rgba(220, 232, 245, 0.28)',
                  color: '#FFFFFF',
                }}
              >
                Làm mới số liệu
              </Button>
            </Flex>
          </div>

          <div style={{ paddingRight: 12 }}>
            <MoonOrbit3D size={112} interactive={false} />
          </div>
        </Flex>
      </div>

      {/* Quick Actions */}
      <Flex gap={10} wrap align="center">
        <Typography.Text style={{ color: '#8190A5', fontWeight: 600, fontSize: 12.5, marginRight: 4 }}>
          THAO TÁC NHANH:
        </Typography.Text>
        {quickActions.map((act) => {
          const Icon = act.icon;
          return (
            <button key={act.label} type="button" className="bm-quick-action" onClick={() => navigate(act.path)}>
              <Icon size={16} color="#1677FF" />
              <span>{act.label}</span>
            </button>
          );
        })}
      </Flex>

      {/* 5 Animated KPI Statistic Cards */}
      <Row gutter={[16, 16]}>
        {kpiCards.map((item) => {
          const Icon = item.icon;
          return (
            <Col key={item.title} xs={24} sm={12} xl={{ flex: '20%' }}>
              <Card className="bm-kpi-card" onClick={() => navigate(item.path)} styles={{ body: { padding: 20 } }}>
                {loading ? (
                  <Skeleton active paragraph={{ rows: 1 }} />
                ) : (
                  <Flex justify="space-between" align="flex-start" gap={12}>
                    <div style={{ minWidth: 0 }}>
                      <Typography.Text style={{ color: '#8190A5', fontSize: 13, fontWeight: 500 }}>
                        {item.title}
                      </Typography.Text>
                      <div
                        style={{
                          fontSize: 28,
                          fontWeight: 700,
                          color: item.valueColor || '#061A2F',
                          lineHeight: 1.25,
                          margin: '6px 0 4px',
                        }}
                      >
                        <CountUpNumber value={item.value} />
                      </div>
                      <Typography.Text style={{ color: '#8190A5', fontSize: 12 }} ellipsis>
                        {item.sub}
                      </Typography.Text>
                    </div>
                    <div className="bm-kpi-icon" style={{ background: item.iconBg }}>
                      <Icon size={20} color={item.iconColor} />
                    </div>
                  </Flex>
                )}
              </Card>
            </Col>
          );
        })}
      </Row>

      {/* Charts Row */}
      <Row gutter={[16, 16]}>
        <Col xs={24} lg={8}>
          <Card title="Tỷ lệ lấp đầy & Tiến độ thu phí" loading={loading} style={{ height: '100%' }}>
            <Chart options={radialOptions} series={[occupiedRatio, paidRatio]} type="radialBar" height={275} />
            <Flex justify="space-between" style={{ marginTop: 8, paddingTop: 12, borderTop: '1px solid #EEF3F9' }}>
              <div>
                <Typography.Text style={{ fontSize: 12, color: '#8190A5', display: 'block' }}>Đã thu</Typography.Text>
                <Typography.Text strong style={{ color: '#16A34A' }}>
                  {formatMoney(ps.totalCollected)}
                </Typography.Text>
              </div>
              <div style={{ textAlign: 'right' }}>
                <Typography.Text style={{ fontSize: 12, color: '#8190A5', display: 'block' }}>Còn nợ</Typography.Text>
                <Typography.Text strong style={{ color: '#EF4444' }}>
                  {formatMoney(ps.totalOutstanding)}
                </Typography.Text>
              </div>
            </Flex>
          </Card>
        </Col>

        <Col xs={24} lg={8}>
          <Card title="Nhân khẩu theo loại cư trú" loading={loading} style={{ height: '100%' }}>
            {hasResidents ? (
              <Chart options={residentDonutOptions} series={residentSeries} type="donut" height={295} />
            ) : (
              <BlueMoonEmpty title="Chưa có dữ liệu nhân khẩu" description="Thêm nhân khẩu để xem phân bổ cư trú." />
            )}
          </Card>
        </Col>

        <Col xs={24} lg={8}>
          <Card
            title="Thu phí theo đợt thu"
            loading={loading}
            style={{ height: '100%' }}
            extra={
              <Button type="link" size="small" onClick={() => navigate('/statistics')}>
                Chi tiết
              </Button>
            }
          >
            {periods.length > 0 ? (
              <Chart options={periodBarOptions} series={periodBarSeries} type="bar" height={295} />
            ) : (
              <BlueMoonEmpty
                title="Chưa có đợt thu phí nào"
                description="Tạo đợt thu đầu tiên để theo dõi biểu đồ doanh thu."
                action={
                  <Button type="primary" size="small" onClick={() => navigate('/fee-periods')}>
                    Tạo đợt thu
                  </Button>
                }
              />
            )}
          </Card>
        </Col>
      </Row>

      {/* Recent Activity Logs */}
      <Card
        title="Hoạt động gần đây"
        loading={loading}
        extra={
          <Button type="link" size="small" onClick={() => navigate('/activity-logs')}>
            Xem toàn bộ nhật ký →
          </Button>
        }
      >
        <Table
          rowKey="id"
          size="middle"
          pagination={{ pageSize: 5, hideOnSinglePage: true }}
          dataSource={recentLogs}
          columns={[
            { title: 'Thời gian', dataIndex: 'createdAt', width: 165, render: formatDateTime },
            {
              title: 'Tài khoản',
              dataIndex: 'username',
              width: 130,
              render: (u) => <Typography.Text strong>{u}</Typography.Text>,
            },
            {
              title: 'Hành động',
              dataIndex: 'action',
              width: 140,
              render: (action) => <Tag color={ACTION_COLORS[action] || 'blue'}>{action}</Tag>,
            },
            { title: 'Nội dung', dataIndex: 'description' },
          ]}
        />
      </Card>
    </Flex>
  );
}

export default Dashboard;
