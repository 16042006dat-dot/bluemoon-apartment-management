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
 * Trang tổng quan hệ thống BlueMoon (5-Star Executive Dashboard).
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
      iconColor: '#B8860B',
      bars: [45, 62, 74, 86, 100],
      barColor: '#D4AF37',
      path: '/apartments',
    },
    {
      title: 'Căn hộ đang ở',
      value: d.occupiedApartments ?? 0,
      sub: `Tỷ lệ lấp đầy ${occupiedRatio}%`,
      icon: Home,
      iconColor: '#1D4ED8',
      bars: [50, 66, 72, 80, Math.max(30, occupiedRatio)],
      barColor: '#1D4ED8',
      path: '/apartments',
    },
    {
      title: 'Tổng số nhân khẩu',
      value: d.totalResidents ?? 0,
      sub: `${d.tempResidents ?? 0} tạm trú · ${d.tempAwayResidents ?? 0} tạm vắng`,
      icon: Users,
      iconColor: '#15803D',
      bars: [42, 58, 70, 84, 94],
      barColor: '#15803D',
      path: '/residents',
    },
    {
      title: 'Phương tiện đang gửi',
      value: d.activeVehicles ?? 0,
      sub: 'Xe máy & ô tô hoạt động',
      icon: Car,
      iconColor: '#B8860B',
      bars: [36, 52, 64, 72, 88],
      barColor: '#C5A059',
      path: '/vehicles',
    },
    {
      title: 'Số hộ còn nợ phí',
      value: ps.unpaidApartments ?? 0,
      sub: `Còn nợ: ${formatMoney(ps.totalOutstanding)}`,
      icon: AlertCircle,
      iconColor: (ps.unpaidApartments ?? 0) > 0 ? '#DC2626' : '#15803D',
      valueColor: (ps.unpaidApartments ?? 0) > 0 ? '#DC2626' : '#15803D',
      bars: [78, 66, 54, 48, (ps.unpaidApartments ?? 0) > 0 ? 64 : 25],
      barColor: (ps.unpaidApartments ?? 0) > 0 ? '#DC2626' : '#15803D',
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
    colors: ['#1D4ED8', '#D4AF37'],
    plotOptions: {
      radialBar: {
        hollow: { size: '46%' },
        track: { background: '#F3EFE7' },
        dataLabels: {
          name: { fontSize: '13px', color: '#5C677D' },
          value: { fontSize: '20px', fontWeight: 700, color: '#14213D' },
          total: {
            show: true,
            label: 'Thu phí',
            color: '#5C677D',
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
    colors: ['#15803D', '#1D4ED8', '#D4AF37'],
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
              color: '#5C677D',
              formatter: () => `${d.totalResidents ?? 0}`,
            },
          },
        },
      },
    },
    legend: { position: 'bottom', fontSize: '13px' },
  };

  // Chart 3: Smooth Spline Area Chart — Đã thu (Sapphire) & Còn nợ (Champagne Gold)
  const periodAreaOptions = {
    chart: { type: 'area', fontFamily: "'Be Vietnam Pro', sans-serif", toolbar: { show: false } },
    colors: ['#1D4ED8', '#D4AF37'],
    stroke: { curve: 'smooth', width: 2.5 },
    fill: {
      type: 'gradient',
      gradient: { shadeIntensity: 1, opacityFrom: 0.34, opacityTo: 0.04, stops: [0, 95, 100] },
    },
    dataLabels: { enabled: false },
    grid: { borderColor: '#EFE9DC', strokeDashArray: 4 },
    xaxis: {
      categories: periods.map((p) => `${p.feeTypeName} (${p.feePeriodName})`),
      labels: { style: { colors: '#5C677D', fontSize: '11.5px' }, rotate: -15 },
    },
    yaxis: {
      labels: {
        style: { colors: '#5C677D', fontSize: '12px' },
        formatter: (v) => (v >= 1_000_000 ? `${(v / 1_000_000).toFixed(1)}M` : `${Math.round(v / 1000)}k`),
      },
    },
    tooltip: { y: { formatter: (v) => formatMoney(v) } },
    legend: { position: 'top', horizontalAlign: 'right' },
  };

  const periodAreaSeries = [
    { name: 'Đã thu', data: periods.map((p) => Number(p.totalCollected || 0)) },
    {
      name: 'Còn nợ',
      data: periods.map((p) => Math.max(0, Number(p.totalDue || 0) - Number(p.totalCollected || 0))),
    },
  ];

  return (
    <Flex vertical gap={20}>
      {/* 5-Star Executive Welcome Banner */}
      <div className="bm-welcome-banner">
        {/* Architectural twin-tower silhouette accent on right */}
        <svg
          aria-hidden="true"
          viewBox="0 0 260 190"
          style={{
            position: 'absolute',
            right: 12,
            bottom: 0,
            width: 240,
            height: 175,
            opacity: 0.36,
            pointerEvents: 'none',
          }}
        >
          <rect x="30" y="55" width="62" height="135" rx="2" fill="#0B1E38" stroke="#D4AF37" strokeWidth="1" />
          <rect x="108" y="25" width="76" height="165" rx="2" fill="#0F294A" stroke="#E5C158" strokeWidth="1.2" />
          <rect x="196" y="72" width="48" height="118" rx="2" fill="#0B1E38" stroke="#D4AF37" strokeWidth="0.9" />
          {[
            [44, 74], [66, 74], [44, 98], [66, 122], [122, 46], [148, 46], [122, 72], [148, 98], [122, 124], [208, 92],
          ].map(([x, y], i) => (
            <rect key={i} x={x} y={y} width="12" height="5" rx="1" fill="#F3E5AB" fillOpacity="0.85" />
          ))}
        </svg>

        <Flex justify="space-between" align="center" wrap gap={20} style={{ position: 'relative', zIndex: 2 }}>
          <div style={{ maxWidth: 640 }}>
            <div className="bm-welcome-pill">
              <Sparkles size={13} color="#E5C158" />
              <span>SMART LIVING – BETTER MANAGEMENT</span>
            </div>
            <Typography.Title level={2} className="bm-welcome-title">
              {getGreeting()}, {user?.fullName || user?.username || 'BlueMoon Admin'}!
            </Typography.Title>
            <Typography.Text style={{ color: 'rgba(226, 232, 240, 0.86)', fontSize: 14.5 }}>
              Chào mừng đến với hệ thống quản lý chung cư hạng sang BlueMoon. Theo dõi toàn diện căn hộ, nhân khẩu,
              phương tiện và doanh thu theo thời gian thực.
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
                  background: 'rgba(255, 255, 255, 0.08)',
                  borderColor: 'rgba(243, 229, 171, 0.35)',
                  color: '#F3E5AB',
                }}
              >
                Làm mới số liệu
              </Button>
            </Flex>
          </div>

          <div style={{ paddingRight: 8 }}>
            <MoonOrbit3D size={185} interactive={false} />
          </div>
        </Flex>
      </div>

      {/* Quick Actions Bar */}
      <Flex gap={10} wrap align="center">
        <Typography.Text
          style={{
            color: '#5C677D',
            fontWeight: 700,
            fontSize: 11.5,
            letterSpacing: '0.08em',
            marginRight: 4,
          }}
        >
          THAO TÁC NHANH:
        </Typography.Text>
        {quickActions.map((act) => {
          const Icon = act.icon;
          return (
            <button key={act.label} type="button" className="bm-quick-action" onClick={() => navigate(act.path)}>
              <Icon size={15} color="#B8860B" />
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
                  <Flex vertical gap={10}>
                    <Flex justify="space-between" align="flex-start" gap={12}>
                      <div style={{ minWidth: 0 }}>
                        <Typography.Text style={{ color: '#5C677D', fontSize: 13, fontWeight: 500 }}>
                          {item.title}
                        </Typography.Text>
                        <div
                          style={{
                            fontSize: 28,
                            fontWeight: 700,
                            color: item.valueColor || '#14213D',
                            lineHeight: 1.25,
                            marginTop: 6,
                          }}
                        >
                          <CountUpNumber value={item.value} />
                        </div>
                      </div>
                      <div className="bm-kpi-icon">
                        <Icon size={20} color={item.iconColor} />
                      </div>
                    </Flex>
                    <Flex justify="space-between" align="flex-end" gap={8}>
                      <Typography.Text style={{ color: '#5C677D', fontSize: 12 }} ellipsis>
                        {item.sub}
                      </Typography.Text>
                      <div className="bm-mini-bars" aria-hidden="true">
                        {item.bars.map((h, idx) => (
                          <span
                            key={idx}
                            style={{
                              height: `${Math.max(25, h)}%`,
                              background: item.barColor,
                              opacity: 0.38 + idx * 0.14,
                            }}
                          />
                        ))}
                      </div>
                    </Flex>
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
            <Flex justify="space-between" style={{ marginTop: 8, paddingTop: 12, borderTop: '1px solid #F1E8D8' }}>
              <div>
                <Typography.Text style={{ fontSize: 12, color: '#5C677D', display: 'block' }}>Đã thu</Typography.Text>
                <Typography.Text strong style={{ color: '#15803D' }}>
                  {formatMoney(ps.totalCollected)}
                </Typography.Text>
              </div>
              <div style={{ textAlign: 'right' }}>
                <Typography.Text style={{ fontSize: 12, color: '#5C677D', display: 'block' }}>Còn nợ</Typography.Text>
                <Typography.Text strong style={{ color: '#DC2626' }}>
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
            title="Biểu đồ thu phí & công nợ theo đợt"
            loading={loading}
            style={{ height: '100%' }}
            extra={
              <Button type="link" size="small" onClick={() => navigate('/statistics')}>
                Chi tiết
              </Button>
            }
          >
            {periods.length > 0 ? (
              <Chart options={periodAreaOptions} series={periodAreaSeries} type="area" height={295} />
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
