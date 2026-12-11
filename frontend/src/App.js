import { Suspense, lazy, useEffect, useState } from 'react';
import { BrowserRouter, Navigate, Outlet, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import {
  App as AntApp,
  Avatar,
  Badge,
  Breadcrumb,
  Button,
  ConfigProvider,
  Drawer,
  Dropdown,
  Flex,
  Grid,
  Layout,
  Menu,
  Popover,
  Typography,
} from 'antd';
import {
  BarChart3,
  Bell,
  Building2,
  CalendarRange,
  Car,
  ChevronDown,
  History,
  Home,
  KeyRound,
  LayoutDashboard,
  LogOut,
  Menu as MenuIcon,
  MessageSquareText,
  ReceiptText,
  ShieldCheck,
  User as UserIcon,
  Users as UsersIcon,
} from 'lucide-react';
import viVN from 'antd/locale/vi_VN';
import dayjs from 'dayjs';
import 'dayjs/locale/vi';
import axiosClient from './api/axiosClient';
import BlueMoonEmpty from './components/BlueMoonEmpty';
import BlueMoonLoading from './components/BlueMoonLoading';
import BlueMoonLogo from './components/BlueMoonLogo';
import ChangePasswordModal from './components/ChangePasswordModal';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ROLES } from './utils/constants';
import { formatMoney } from './utils/format';
import ActivityLogs from './pages/ActivityLogs';
import Apartments from './pages/Apartments';
import FeePeriodDetail from './pages/FeePeriodDetail';
import FeePeriods from './pages/FeePeriods';
import FeeTypes from './pages/FeeTypes';
import Feedbacks from './pages/Feedbacks';
import ForgotPassword from './pages/ForgotPassword';
import Login, { homePathFor } from './pages/Login';
import MyPayments from './pages/MyPayments';
import Register from './pages/Register';
import Residents from './pages/Residents';
import Users from './pages/Users';
import Vehicles from './pages/Vehicles';

dayjs.locale('vi');

const Dashboard = lazy(() => import('./pages/Dashboard'));
const Statistics = lazy(() => import('./pages/Statistics'));

const { Header, Sider, Content } = Layout;

const BLUEMOON_THEME = {
  token: {
    colorPrimary: '#1D4ED8',
    colorSuccess: '#15803D',
    colorWarning: '#D97706',
    colorError: '#DC2626',
    colorInfo: '#1D4ED8',
    colorTextBase: '#14213D',
    colorTextSecondary: '#5C677D',
    colorBorder: '#E6D5B8',
    colorBorderSecondary: '#F1E8D8',
    colorBgLayout: '#FAF8F5',
    borderRadius: 10,
    fontFamily: "'Be Vietnam Pro', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif",
  },
};

const navIcon = (Icon) => <Icon size={18} className="bm-nav-icon" strokeWidth={1.9} />;

const FEE_MENU = [
  { key: '/fee-types', icon: navIcon(ReceiptText), label: 'Loại phí' },
  { key: '/fee-periods', icon: navIcon(CalendarRange), label: 'Đợt thu' },
  { key: '/statistics', icon: navIcon(BarChart3), label: 'Thống kê' },
];

/** Menu bên trái theo vai trò. */
const MENUS = {
  ADMIN: [
    { key: '/dashboard', icon: navIcon(LayoutDashboard), label: 'Tổng quan' },
    { key: '/apartments', icon: navIcon(Building2), label: 'Căn hộ' },
    { key: '/residents', icon: navIcon(UsersIcon), label: 'Nhân khẩu' },
    { key: '/vehicles', icon: navIcon(Car), label: 'Xe gửi' },
    ...FEE_MENU,
    { key: '/feedbacks', icon: navIcon(MessageSquareText), label: 'Phản ánh' },
    { key: '/users', icon: navIcon(ShieldCheck), label: 'Tài khoản' },
    { key: '/activity-logs', icon: navIcon(History), label: 'Nhật ký' },
  ],
  ACCOUNTANT: FEE_MENU,
  USER: [{ key: '/my-payments', icon: navIcon(Home), label: 'Căn hộ của tôi' }],
};

const PAGE_META = {
  '/dashboard': { title: 'Tổng quan', crumb: 'Tổng quan' },
  '/apartments': { title: 'Quản lý căn hộ', crumb: 'Căn hộ' },
  '/residents': { title: 'Quản lý nhân khẩu', crumb: 'Nhân khẩu' },
  '/vehicles': { title: 'Phương tiện gửi xe', crumb: 'Xe gửi' },
  '/fee-types': { title: 'Danh mục loại phí', crumb: 'Loại phí' },
  '/fee-periods': { title: 'Quản lý đợt thu', crumb: 'Đợt thu' },
  '/statistics': { title: 'Thống kê & Báo cáo', crumb: 'Thống kê' },
  '/feedbacks': { title: 'Phản ánh cư dân', crumb: 'Phản ánh' },
  '/users': { title: 'Quản lý tài khoản', crumb: 'Tài khoản' },
  '/activity-logs': { title: 'Nhật ký thao tác', crumb: 'Nhật ký' },
  '/my-payments': { title: 'Căn hộ của tôi', crumb: 'Căn hộ của tôi' },
};

function resolvePageMeta(pathname) {
  if (pathname.startsWith('/fee-periods/')) {
    return { title: 'Chi tiết đợt thu & Hóa đơn', crumb: 'Chi tiết đợt thu', parent: { label: 'Đợt thu', path: '/fee-periods' } };
  }
  const match = Object.entries(PAGE_META).find(([key]) => pathname.startsWith(key));
  return match ? match[1] : { title: 'BlueMoon', crumb: 'Trang chủ' };
}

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

/** Khung giao diện Luxury Moonlight: Sidebar Midnight Navy + Header trắng có Breadcrumb & Avatar. */
function MainLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const screens = Grid.useBreakpoint();
  const isMobile = !screens.lg;

  const { user, logout } = useAuth();
  const [collapsed, setCollapsed] = useState(false);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [passwordOpen, setPasswordOpen] = useState(false);
  const [alerts, setAlerts] = useState([]);

  useEffect(() => {
    let active = true;
    if (user?.role === 'USER') {
      axiosClient
        .get('/user/my-bills')
        .then((list) => {
          if (!active) return;
          const unpaid = list.filter((b) => b.amountDue !== null && b.status !== 'PAID');
          setAlerts(
            unpaid.map((b) => ({
              id: `bill-${b.id}`,
              title: `${b.feeTypeName} — ${b.feePeriodName}`,
              desc: `Còn thiếu ${formatMoney(b.remaining)}`,
              path: '/my-payments',
            }))
          );
        })
        .catch(() => {});
    } else if (user?.role === 'ADMIN') {
      axiosClient
        .get('/admin/feedbacks', { params: { status: 'PENDING' } })
        .then((list) => {
          if (!active) return;
          setAlerts(
            list.map((f) => ({
              id: `fb-${f.id}`,
              title: `Căn ${f.apartmentCode}: ${f.title}`,
              desc: 'Phản ánh mới đang chờ Ban quản trị xử lý',
              path: '/feedbacks',
            }))
          );
        })
        .catch(() => {});
    }
    return () => {
      active = false;
    };
  }, [user?.role, location.pathname]);

  const menuItems = MENUS[user?.role] || [];
  const selectedKey = menuItems.find((item) => location.pathname.startsWith(item.key))?.key;
  const pageMeta = resolvePageMeta(location.pathname);

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  const handleNavClick = ({ key }) => {
    navigate(key);
    if (isMobile) setDrawerOpen(false);
  };

  const displayName = user?.fullName || user?.username || 'User';
  const initials = displayName
    .split(/\s+/)
    .filter(Boolean)
    .slice(-2)
    .map((p) => p[0]?.toUpperCase())
    .join('');

  const userMenuItems = [
    {
      key: 'profile',
      disabled: true,
      label: (
        <Flex vertical style={{ padding: '4px 0' }}>
          <Typography.Text strong style={{ color: '#172B4D' }}>
            {displayName}
          </Typography.Text>
          <Typography.Text style={{ fontSize: 12, color: '#8190A5' }}>
            @{user?.username} · {ROLES[user?.role]?.label}
          </Typography.Text>
        </Flex>
      ),
    },
    { type: 'divider' },
    {
      key: 'password',
      icon: <KeyRound size={15} />,
      label: 'Đổi mật khẩu',
      onClick: () => setPasswordOpen(true),
    },
    {
      key: 'logout',
      danger: true,
      icon: <LogOut size={15} />,
      label: 'Đăng xuất',
      onClick: handleLogout,
    },
  ];

  const notificationContent = (
    <div style={{ width: 300 }}>
      <Typography.Text strong style={{ display: 'block', marginBottom: 8 }}>
        Thông báo ({alerts.length})
      </Typography.Text>
      {alerts.length === 0 ? (
        <Typography.Text style={{ fontSize: 12.5, color: '#5C677D' }}>
          Không có thông báo mới. Hệ thống đang hoạt động ổn định.
        </Typography.Text>
      ) : (
        <Flex vertical gap={8} style={{ maxHeight: 260, overflowY: 'auto' }}>
          {alerts.slice(0, 6).map((a) => (
            <div
              key={a.id}
              onClick={() => navigate(a.path)}
              style={{
                padding: '8px 10px',
                borderRadius: 10,
                background: '#FDF8EE',
                border: '1px solid rgba(212, 175, 55, 0.35)',
                cursor: 'pointer',
              }}
            >
              <Typography.Text strong style={{ fontSize: 12.5, display: 'block', color: '#14213D' }}>
                {a.title}
              </Typography.Text>
              <Typography.Text style={{ fontSize: 12, color: '#5C677D' }}>{a.desc}</Typography.Text>
            </div>
          ))}
        </Flex>
      )}
    </div>
  );

  const sidebarMenu = (
    <>
      <div className="bm-sider-brand" onClick={() => navigate(homePathFor(user))}>
        <BlueMoonLogo variant="dark" collapsed={!isMobile && collapsed} width={204} />
      </div>
      <Menu
        theme="dark"
        mode="inline"
        className="bm-sider-menu"
        selectedKeys={selectedKey ? [selectedKey] : []}
        items={menuItems}
        onClick={handleNavClick}
      />
    </>
  );

  const breadcrumbItems = [
    {
      title: (
        <span style={{ cursor: 'pointer' }} onClick={() => navigate(homePathFor(user))}>
          BlueMoon
        </span>
      ),
    },
    ...(pageMeta.parent
      ? [
          {
            title: (
              <span style={{ cursor: 'pointer' }} onClick={() => navigate(pageMeta.parent.path)}>
                {pageMeta.parent.label}
              </span>
            ),
          },
        ]
      : []),
    { title: pageMeta.crumb },
  ];

  return (
    <Layout className="bm-app-layout">
      {!isMobile ? (
        <Sider
          className="bm-sider"
          collapsible
          collapsed={collapsed}
          onCollapse={setCollapsed}
          width={244}
          collapsedWidth={76}
        >
          {sidebarMenu}
        </Sider>
      ) : (
        <Drawer
          placement="left"
          open={drawerOpen}
          onClose={() => setDrawerOpen(false)}
          width={252}
          styles={{
            body: { padding: 0, background: 'linear-gradient(180deg, #061121 0%, #0B1E38 100%)' },
            header: { display: 'none' },
          }}
        >
          {sidebarMenu}
        </Drawer>
      )}

      <Layout>
        <Header className="bm-header">
          <Flex align="center" gap={12}>
            {isMobile && (
              <Button
                type="text"
                aria-label="Mở menu"
                icon={<MenuIcon size={20} />}
                onClick={() => setDrawerOpen(true)}
              />
            )}
            <Flex vertical style={{ lineHeight: 1.2 }}>
              <Breadcrumb items={breadcrumbItems} style={{ fontSize: 12 }} />
              <Typography.Title level={5} style={{ margin: '2px 0 0', color: '#14213D', fontWeight: 700 }}>
                {pageMeta.title}
              </Typography.Title>
            </Flex>
          </Flex>

          <Flex align="center" gap={12}>
            <Popover content={notificationContent} trigger="click" placement="bottomRight">
              <Button
                type="text"
                shape="circle"
                aria-label="Thông báo"
                icon={
                  <Badge count={alerts.length} size="small" color="#D4AF37" offset={[-2, 2]}>
                    <Bell size={18} color="#5C677D" />
                  </Badge>
                }
              />
            </Popover>

            <Dropdown menu={{ items: userMenuItems }} trigger={['click']} placement="bottomRight">
              <div className="bm-header-user">
                <Avatar
                  size={36}
                  style={{
                    background: 'linear-gradient(135deg, #0B1E38 0%, #14213D 100%)',
                    border: '2px solid #D4AF37',
                    color: '#F3E5AB',
                    fontWeight: 700,
                    fontSize: 13,
                  }}
                  icon={!initials ? <UserIcon size={16} /> : undefined}
                >
                  {initials}
                </Avatar>
                {!isMobile && (
                  <Flex vertical style={{ lineHeight: 1.2 }}>
                    <Typography.Text strong style={{ fontSize: 13.5, color: '#14213D' }}>
                      {displayName}
                    </Typography.Text>
                    <Typography.Text style={{ fontSize: 11.5, color: '#8A6212', fontWeight: 500 }}>
                      {ROLES[user?.role]?.label}
                      {user?.role === 'ADMIN' ? ' · General Manager' : ''}
                    </Typography.Text>
                  </Flex>
                )}
                <ChevronDown size={15} color="#8A6212" />
              </div>
            </Dropdown>
          </Flex>
        </Header>

        <Content style={{ margin: isMobile ? 14 : 24 }}>
          <div key={location.pathname} className="bm-page-enter">
            <Suspense fallback={<BlueMoonLoading />}>
              <Outlet />
            </Suspense>
          </div>
        </Content>
      </Layout>

      <ChangePasswordModal open={passwordOpen} onClose={() => setPasswordOpen(false)} />
    </Layout>
  );
}

function HomeRedirect() {
  const { isAuthenticated, user } = useAuth();
  return <Navigate to={isAuthenticated ? homePathFor(user) : '/login'} replace />;
}

function App() {
  return (
    <ConfigProvider locale={viVN} theme={BLUEMOON_THEME} renderEmpty={() => <BlueMoonEmpty />}>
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
