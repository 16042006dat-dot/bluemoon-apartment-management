import { Suspense, lazy, useState } from 'react';
import { BrowserRouter, Navigate, Outlet, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { App as AntApp, Button, ConfigProvider, Flex, Layout, Menu, Spin, Tag, Typography } from 'antd';
import {
  BarChartOutlined,
  CalendarOutlined,
  CarOutlined,
  DashboardOutlined,
  DollarOutlined,
  FileTextOutlined,
  HistoryOutlined,
  HomeOutlined,
  IdcardOutlined,
  KeyOutlined,
  LogoutOutlined,
  TeamOutlined,
} from '@ant-design/icons';
import viVN from 'antd/locale/vi_VN';
import dayjs from 'dayjs';
import 'dayjs/locale/vi';
import ChangePasswordModal from './components/ChangePasswordModal';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ROLES } from './utils/constants';
import ActivityLogs from './pages/ActivityLogs';
import Apartments from './pages/Apartments';
import Dashboard from './pages/Dashboard';
import FeePeriodDetail from './pages/FeePeriodDetail';
import FeePeriods from './pages/FeePeriods';
import FeeTypes from './pages/FeeTypes';
import ForgotPassword from './pages/ForgotPassword';
import Login, { homePathFor } from './pages/Login';
import MyPayments from './pages/MyPayments';
import Register from './pages/Register';
import Residents from './pages/Residents';
import Users from './pages/Users';
import Vehicles from './pages/Vehicles';

dayjs.locale('vi');

// Thư viện biểu đồ khá nặng nên chỉ tải khi mở trang Thống kê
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
    { key: '/residents', icon: <IdcardOutlined />, label: 'Nhân khẩu' },
    { key: '/vehicles', icon: <CarOutlined />, label: 'Xe gửi' },
    ...FEE_MENU,
    { key: '/users', icon: <TeamOutlined />, label: 'Tài khoản' },
    { key: '/activity-logs', icon: <HistoryOutlined />, label: 'Nhật ký' },
  ],
  ACCOUNTANT: FEE_MENU,
  USER: [{ key: '/my-payments', icon: <FileTextOutlined />, label: 'Căn hộ của tôi' }],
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

/** Khung giao diện: menu bên trái + header (tên người dùng, đăng xuất) + nội dung trang. */
function MainLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const { user, logout } = useAuth();
  const [collapsed, setCollapsed] = useState(false);
  const [passwordOpen, setPasswordOpen] = useState(false);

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
              <Typography.Text strong>{user?.fullName || user?.username}</Typography.Text>
              <Tag color={ROLES[user?.role]?.color}>{ROLES[user?.role]?.label}</Tag>
              <Button icon={<KeyOutlined />} onClick={() => setPasswordOpen(true)}>
                Đổi mật khẩu
              </Button>
              <Button icon={<LogoutOutlined />} onClick={handleLogout}>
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
                  <Route path="/my-payments" element={<MyPayments />} />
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
