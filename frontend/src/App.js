import { Suspense, lazy, useEffect, useState } from 'react';
import { BrowserRouter, Navigate, Outlet, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { App as AntApp, Avatar, Badge, Button, ConfigProvider, Flex, Layout, Menu, Popover, Spin, Tag, Typography } from 'antd';
import {
  BarChartOutlined,
  BellOutlined,
  CalendarOutlined,
  CarOutlined,
  DashboardOutlined,
  DollarOutlined,
  HistoryOutlined,
  HomeOutlined,
  KeyOutlined,
  LogoutOutlined,
  MessageOutlined,
  TeamOutlined,
  UserOutlined,
} from '@ant-design/icons';
import viVN from 'antd/locale/vi_VN';
import dayjs from 'dayjs';
import 'dayjs/locale/vi';
import axiosClient from './api/axiosClient';
import { AuthProvider, useAuth } from './context/AuthContext';
import ChangePasswordModal from './components/ChangePasswordModal';
import ProfileModal from './components/ProfileModal';
import { ROLES } from './utils/constants';
import { formatMoney } from './utils/format';
import Login, { homePathFor } from './pages/Login';
import ActivityLogs from './pages/ActivityLogs';
import Apartments from './pages/Apartments';
import FeePeriodDetail from './pages/FeePeriodDetail';
import FeePeriods from './pages/FeePeriods';
import FeeTypes from './pages/FeeTypes';
import Feedbacks from './pages/Feedbacks';
import ForgotPassword from './pages/ForgotPassword';
import MyPayments from './pages/MyPayments';
import Register from './pages/Register';
import Residents from './pages/Residents';
import Users from './pages/Users';
import Vehicles from './pages/Vehicles';

dayjs.locale('vi');

// Chỉ tải các trang có biểu đồ nặng khi người dùng mở
const Dashboard = lazy(() => import('./pages/Dashboard'));
const Statistics = lazy(() => import('./pages/Statistics'));

const { Header, Sider, Content } = Layout;

const FEE_MENU = [
  { key: '/fee-types', icon: <DollarOutlined />, label: 'Loại phí' },
  { key: '/fee-periods', icon: <CalendarOutlined />, label: 'Đợt thu' },
  { key: '/statistics', icon: <BarChartOutlined />, label: 'Thống kê' },
];

/** Menu bên trái theo vai trò. */
const MENUS = {
  ADMIN: [
    { key: '/dashboard', icon: <DashboardOutlined />, label: 'Tổng quan' },
    { key: '/apartments', icon: <HomeOutlined />, label: 'Căn hộ' },
    { key: '/residents', icon: <TeamOutlined />, label: 'Nhân khẩu' },
    { key: '/vehicles', icon: <CarOutlined />, label: 'Xe gửi' },
    ...FEE_MENU,
    { key: '/feedbacks', icon: <MessageOutlined />, label: 'Phản ánh' },
    { key: '/users', icon: <UserOutlined />, label: 'Tài khoản' },
    { key: '/activity-logs', icon: <HistoryOutlined />, label: 'Nhật ký' },
  ],
  ACCOUNTANT: FEE_MENU,
  USER: [
    { key: '/my-apartment', icon: <HomeOutlined />, label: 'Căn hộ của tôi' },
    { key: '/my-payments', icon: <DollarOutlined />, label: 'Hóa đơn & Thanh toán' },
    { key: '/my-residents', icon: <TeamOutlined />, label: 'Nhân khẩu' },
    { key: '/my-vehicles', icon: <CarOutlined />, label: 'Xe gửi' },
    { key: '/my-feedbacks', icon: <MessageOutlined />, label: 'Phản ánh' },
  ],
};

/**
 * Bảo vệ trang: chưa đăng nhập -> chuyển sang /login;
 * đăng nhập rồi nhưng sai vai trò -> về trang chủ của vai trò đó.
 */
function ProtectedRoute({ roles }) {
  const { isAuthenticated, user } = useAuth();
  const location = useLocation();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  if (!roles.includes(user.role)) {
    return <Navigate to={homePathFor(user)} replace />;
  }
  return <Outlet />;
}

/** Khung giao diện: menu bên trái + header (chuông thông báo, thông tin cá nhân, đổi mật khẩu, đăng xuất) + nội dung. */
function MainLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const { user, logout } = useAuth();
  const [collapsed, setCollapsed] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const [passwordOpen, setPasswordOpen] = useState(false);
  const [alerts, setAlerts] = useState([]);
  const [unreadNoticeCount, setUnreadNoticeCount] = useState(0);

  const loadAlerts = () => {
    if (user?.role === 'USER') {
      Promise.all([
        axiosClient.get('/user/my-notifications').catch(() => []),
        axiosClient.get('/user/my-bills').catch(() => []),
      ]).then(([notices, list]) => {
        const unreadNotices = notices.filter((n) => !n.read);
        setUnreadNoticeCount(unreadNotices.length);
        const noticeAlerts = unreadNotices.map((n) => ({
          id: `notice-${n.id}`,
          title: n.title,
          desc: n.message,
          path: '/my-payments',
        }));
        const unpaidAlerts = list
          .filter((b) => b.status !== 'PAID')
          .map((b) => ({
            id: `bill-${b.id}`,
            title: `${b.feeTypeName} — ${b.feePeriodName}`,
            desc: b.amountDue == null ? 'Khoản thu chưa đóng' : `Còn thiếu ${formatMoney(b.remaining)}`,
            path: '/my-payments',
          }));
        setAlerts([...noticeAlerts, ...unpaidAlerts]);
      });
    } else if (user?.role === 'ADMIN') {
      setUnreadNoticeCount(0);
      Promise.all([
        axiosClient.get('/admin/feedbacks', { params: { status: 'PENDING' } }).catch(() => []),
        axiosClient.get('/admin/users', { params: { enabled: false } }).catch(() => []),
      ]).then(([feedbackList, pendingUsers]) => {
        const fbAlerts = feedbackList.map((f) => ({
          id: `fb-${f.id}`,
          title: `Phản ánh từ căn ${f.apartmentCode}: ${f.title}`,
          desc: `${f.username} vừa gửi phản ánh chờ xử lý`,
          path: '/feedbacks',
        }));
        const userAlerts = pendingUsers.map((u) => ({
          id: `user-${u.id}`,
          title: `Tài khoản mới chờ duyệt: ${u.fullName || u.username}`,
          desc: `Căn hộ ${u.apartmentCode || '—'} (@${u.username})`,
          path: '/users',
        }));
        setAlerts([...fbAlerts, ...userAlerts]);
      });
    }
  };

  useEffect(() => {
    loadAlerts();
    const timer = setInterval(loadAlerts, 15000);
    const onFocus = () => loadAlerts();
    window.addEventListener('focus', onFocus);
    return () => {
      clearInterval(timer);
      window.removeEventListener('focus', onFocus);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user?.role, location.pathname]);

  const handleMarkAllRead = async () => {
    try {
      await axiosClient.put('/user/my-notifications/read-all');
      loadAlerts();
    } catch {
      // bỏ qua lỗi mạng tạm thời
    }
  };

  const notificationContent = (
    <div style={{ width: 320 }}>
      <Flex justify="space-between" align="center" style={{ marginBottom: 8 }}>
        <Typography.Text strong>Thông báo ({alerts.length})</Typography.Text>
        {user?.role === 'USER' && unreadNoticeCount > 0 && (
          <Button type="link" size="small" style={{ padding: 0 }} onClick={handleMarkAllRead}>
            Đánh dấu đã đọc
          </Button>
        )}
      </Flex>
      {alerts.length === 0 ? (
        <Typography.Text type="secondary" style={{ fontSize: 12.5 }}>
          Không có thông báo mới.
        </Typography.Text>
      ) : (
        <Flex vertical gap={8} style={{ maxHeight: 260, overflowY: 'auto' }}>
          {alerts.slice(0, 6).map((a) => (
            <div
              key={a.id}
              onClick={() => navigate(a.path)}
              style={{
                padding: '8px 10px',
                borderRadius: 8,
                background: '#fafafa',
                border: '1px solid #f0f0f0',
                cursor: 'pointer',
              }}
            >
              <Typography.Text strong style={{ fontSize: 12.5, display: 'block' }}>
                {a.title}
              </Typography.Text>
              <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                {a.desc}
              </Typography.Text>
            </div>
          ))}
        </Flex>
      )}
    </div>
  );

  const menuItems = MENUS[user?.role] || [];
  const selectedKey = menuItems.find((item) => location.pathname.startsWith(item.key))?.key;

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider collapsible collapsed={collapsed} onCollapse={setCollapsed} breakpoint="lg">
        <Typography.Title level={4} style={{ color: '#fff', textAlign: 'center', margin: '16px 0' }}>
          {collapsed ? 'BM' : 'BlueMoon'}
        </Typography.Title>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={selectedKey ? [selectedKey] : []}
          items={menuItems}
          onClick={({ key }) => navigate(key)}
        />
      </Sider>
      <Layout>
        <Header style={{ background: '#fff', paddingInline: 24 }}>
          <Flex justify="space-between" align="center" style={{ height: '100%' }}>
            <Typography.Title level={4} style={{ margin: 0 }}>
              Quản lý chung cư BlueMoon
            </Typography.Title>
            <Flex align="center" gap="small">
              <Popover
                content={notificationContent}
                trigger="click"
                placement="bottomRight"
                onOpenChange={(open) => open && loadAlerts()}
              >
                <Button
                  type="text"
                  shape="circle"
                  aria-label="Thông báo"
                  icon={
                    <Badge count={alerts.length} size="small">
                      <BellOutlined style={{ fontSize: 17 }} />
                    </Badge>
                  }
                />
              </Popover>
              <Avatar
                size={30}
                src={user?.avatarUrl || undefined}
                icon={!user?.avatarUrl ? <UserOutlined /> : undefined}
                style={{ backgroundColor: '#1677ff' }}
              />
              <Typography.Text strong>{user?.fullName || user?.username}</Typography.Text>
              <Tag color={ROLES[user?.role]?.color}>{ROLES[user?.role]?.label}</Tag>
              <Button size="small" icon={<UserOutlined />} onClick={() => setProfileOpen(true)}>
                Thông tin cá nhân
              </Button>
              <Button size="small" icon={<KeyOutlined />} onClick={() => setPasswordOpen(true)}>
                Đổi mật khẩu
              </Button>
              <Button size="small" icon={<LogoutOutlined />} onClick={handleLogout}>
                Đăng xuất
              </Button>
            </Flex>
          </Flex>
        </Header>
        <Content style={{ margin: 24 }}>
          <Suspense fallback={<Spin />}>
            <Outlet />
          </Suspense>
        </Content>
      </Layout>
      <ProfileModal open={profileOpen} onClose={() => setProfileOpen(false)} />
      <ChangePasswordModal open={passwordOpen} onClose={() => setPasswordOpen(false)} />
    </Layout>
  );
}

/** Đường dẫn "/" và đường dẫn lạ: về trang chủ theo vai trò (hoặc /login). */
function HomeRedirect() {
  const { isAuthenticated, user } = useAuth();
  return <Navigate to={isAuthenticated ? homePathFor(user) : '/login'} replace />;
}

function App() {
  return (
    <ConfigProvider locale={viVN}>
      <AntApp>
        <AuthProvider>
          <BrowserRouter>
            <Routes>
              <Route path="/login" element={<Login />} />
              <Route path="/register" element={<Register />} />
              <Route path="/forgot-password" element={<ForgotPassword />} />

              <Route element={<ProtectedRoute roles={['ADMIN']} />}>
                <Route element={<MainLayout />}>
                  <Route path="/dashboard" element={<Dashboard />} />
                  <Route path="/apartments" element={<Apartments />} />
                  <Route path="/residents" element={<Residents />} />
                  <Route path="/vehicles" element={<Vehicles />} />
                  <Route path="/feedbacks" element={<Feedbacks />} />
                  <Route path="/users" element={<Users />} />
                  <Route path="/activity-logs" element={<ActivityLogs />} />
                </Route>
              </Route>

              <Route element={<ProtectedRoute roles={['ADMIN', 'ACCOUNTANT']} />}>
                <Route element={<MainLayout />}>
                  <Route path="/fee-types" element={<FeeTypes />} />
                  <Route path="/fee-periods" element={<FeePeriods />} />
                  <Route path="/fee-periods/:id" element={<FeePeriodDetail />} />
                  <Route path="/statistics" element={<Statistics />} />
                </Route>
              </Route>

              <Route element={<ProtectedRoute roles={['USER']} />}>
                <Route element={<MainLayout />}>
                  <Route path="/my-apartment" element={<MyPayments section="overview" />} />
                  <Route path="/my-payments" element={<MyPayments section="bills" />} />
                  <Route path="/my-residents" element={<MyPayments section="residents" />} />
                  <Route path="/my-vehicles" element={<MyPayments section="vehicles" />} />
                  <Route path="/my-feedbacks" element={<MyPayments section="feedbacks" />} />
                </Route>
              </Route>

              <Route path="*" element={<HomeRedirect />} />
            </Routes>
          </BrowserRouter>
        </AuthProvider>
      </AntApp>
    </ConfigProvider>
  );
}

export default App;
