import { useState } from 'react';
import { BrowserRouter, Navigate, Outlet, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { App as AntApp, Button, ConfigProvider, Flex, Layout, Menu, Tag, Typography } from 'antd';
import {
  BarChartOutlined,
  CarOutlined,
  DollarOutlined,
  FileTextOutlined,
  HomeOutlined,
  LogoutOutlined,
  TeamOutlined,
} from '@ant-design/icons';
import viVN from 'antd/locale/vi_VN';
import dayjs from 'dayjs';
import 'dayjs/locale/vi';
import { AuthProvider, useAuth } from './context/AuthContext';
import Login, { homePathFor } from './pages/Login';
import Apartments from './pages/Apartments';
import Payments from './pages/Payments';
import Statistics from './pages/Statistics';
import MyPayments from './pages/MyPayments';
import Register from './pages/Register';
import Users from './pages/Users';
import Vehicles from './pages/Vehicles';

dayjs.locale('vi');

const { Header, Sider, Content } = Layout;

const ADMIN_MENU = [
  { key: '/apartments', icon: <HomeOutlined />, label: 'Căn hộ' },
  { key: '/vehicles', icon: <CarOutlined />, label: 'Xe gửi' },
  { key: '/payments', icon: <DollarOutlined />, label: 'Thu phí' },
  { key: '/statistics', icon: <BarChartOutlined />, label: 'Thống kê' },
  { key: '/users', icon: <TeamOutlined />, label: 'Tài khoản' },
];

const USER_MENU = [{ key: '/my-payments', icon: <FileTextOutlined />, label: 'Phiếu thu của tôi' }];

/**
 * Bảo vệ trang: chưa đăng nhập -> chuyển sang /login;
 * đăng nhập rồi nhưng sai vai trò -> về trang chủ của vai trò đó.
 */
function ProtectedRoute({ role }) {
  const { isAuthenticated, user } = useAuth();
  const location = useLocation();

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  if (role && user.role !== role) {
    return <Navigate to={homePathFor(user)} replace />;
  }
  return <Outlet />;
}

/** Khung giao diện: menu bên trái + header (tên người dùng, đăng xuất) + nội dung trang. */
function MainLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const { user, isAdmin, logout } = useAuth();
  const [collapsed, setCollapsed] = useState(false);

  const menuItems = isAdmin ? ADMIN_MENU : USER_MENU;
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
              <Tag color={isAdmin ? 'blue' : 'green'}>{isAdmin ? 'Quản trị viên' : 'Cư dân'}</Tag>
              <Button icon={<LogoutOutlined />} onClick={handleLogout}>
                Đăng xuất
              </Button>
            </Flex>
          </Flex>
        </Header>
        <Content style={{ margin: 24 }}>
          <Outlet />
        </Content>
      </Layout>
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

              <Route element={<ProtectedRoute role="ADMIN" />}>
                <Route element={<MainLayout />}>
                  <Route path="/apartments" element={<Apartments />} />
                  <Route path="/vehicles" element={<Vehicles />} />
                  <Route path="/payments" element={<Payments />} />
                  <Route path="/statistics" element={<Statistics />} />
                  <Route path="/users" element={<Users />} />
                </Route>
              </Route>

              <Route element={<ProtectedRoute role="USER" />}>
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
