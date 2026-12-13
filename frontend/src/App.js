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
  Tooltip,
  Typography,
  theme as antdTheme,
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
  Moon,
  ReceiptText,
  ShieldCheck,
  Sun,
  User as UserIcon,
  Users as UsersIcon,
} from 'lucide-react';
import viVN from 'antd/locale/vi_VN';
import dayjs from 'dayjs';
import 'dayjs/locale/vi';
import axiosClient, { resolveImageUrl } from './api/axiosClient';
import BlueMoonEmpty from './components/BlueMoonEmpty';
import BlueMoonLoading from './components/BlueMoonLoading';
import BlueMoonLogo from './components/BlueMoonLogo';
import CelestialAmbientCanvas from './components/CelestialAmbientCanvas';
import ChangePasswordModal from './components/ChangePasswordModal';
import ErrorBoundary from './components/ErrorBoundary';
import ProfileModal from './components/ProfileModal';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ThemeProvider, useThemeMode } from './context/ThemeContext';
import { ROLES } from './utils/constants';
import { formatDateTime, formatMoney } from './utils/format';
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

const buildBlueMoonTheme = (isDark) => ({
  algorithm: isDark ? antdTheme.darkAlgorithm : antdTheme.defaultAlgorithm,
  token: isDark
    ? {
        colorPrimary: '#2563EB',
        colorSuccess: '#22C55E',
        colorWarning: '#F59E0B',
        colorError: '#EF4444',
        colorInfo: '#38BDF8',
        colorTextBase: '#F1F5F9',
        colorTextSecondary: '#94A3B8',
        colorBgContainer: '#0C1B31',
        colorBgElevated: '#102442',
        colorBgLayout: '#050E1C',
        colorBorder: 'rgba(212, 175, 55, 0.28)',
        colorBorderSecondary: 'rgba(212, 175, 55, 0.14)',
        borderRadius: 10,
        fontFamily: "'Be Vietnam Pro', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif",
      }
    : {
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
});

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
  USER: [
    { key: '/my-apartment', icon: navIcon(Home), label: 'Căn hộ của tôi' },
    { key: '/my-payments', icon: navIcon(ReceiptText), label: 'Hóa đơn & Thanh toán' },
    { key: '/my-residents', icon: navIcon(UsersIcon), label: 'Nhân khẩu' },
    { key: '/my-vehicles', icon: navIcon(Car), label: 'Xe gửi' },
    { key: '/my-feedbacks', icon: navIcon(MessageSquareText), label: 'Phản ánh' },
  ],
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
  '/my-apartment': { title: 'Căn hộ của tôi', crumb: 'Căn hộ của tôi' },
  '/my-payments': { title: 'Hóa đơn & Thanh toán', crumb: 'Hóa đơn' },
  '/my-residents': { title: 'Nhân khẩu trong hộ', crumb: 'Nhân khẩu' },
  '/my-vehicles': { title: 'Phương tiện gửi xe', crumb: 'Xe gửi' },
  '/my-feedbacks': { title: 'Phản ánh & Yêu cầu', crumb: 'Phản ánh' },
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
  const { isDark, toggleTheme } = useThemeMode();
  const [collapsed, setCollapsed] = useState(false);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const [passwordOpen, setPasswordOpen] = useState(false);
  const [alerts, setAlerts] = useState([]);
  const [unreadNoticeCount, setUnreadNoticeCount] = useState(0);

  const { message } = AntApp.useApp();

  // Chặn lỗi validate form chưa catch (tránh bật màn hình đen chữ đỏ của React dev overlay)
  useEffect(() => {
    const onUnhandledRejection = (event) => {
      const reason = event.reason;
      if (reason && Array.isArray(reason.errorFields)) {
        event.preventDefault();
        const firstMsg = reason.errorFields[0]?.errors?.[0];
        message.warning(firstMsg || 'Vui lòng kiểm tra lại các trường thông tin còn thiếu');
        return;
      }
      if (reason instanceof Error && reason.message) {
        event.preventDefault();
        message.error(`Lỗi thao tác: ${reason.message}`);
      }
    };
    window.addEventListener('unhandledrejection', onUnhandledRejection);
    return () => window.removeEventListener('unhandledrejection', onUnhandledRejection);
  }, [message]);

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
          time: n.createdAt ? formatDateTime(n.createdAt) : '',
          path: '/my-payments',
          isNotice: true,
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
    } else if (user?.role === 'ADMIN' || user?.role === 'ACCOUNTANT') {
      setUnreadNoticeCount(0);
      const isAdmin = user?.role === 'ADMIN';
      Promise.all([
        axiosClient.get('/admin/bills').catch(() => []),
        isAdmin ? axiosClient.get('/admin/feedbacks', { params: { status: 'PENDING' } }).catch(() => []) : Promise.resolve([]),
        isAdmin ? axiosClient.get('/admin/users', { params: { enabled: false } }).catch(() => []) : Promise.resolve([]),
      ]).then(([billList, feedbackList, pendingUsers]) => {
        const paymentAlerts = billList
          .filter((b) => b.paymentProofUrl && b.status !== 'PAID')
          .sort((a, b) => new Date(b.paymentProofUploadedAt || 0) - new Date(a.paymentProofUploadedAt || 0))
          .map((b) => ({
            id: `pay-${b.id}`,
            title: `Cần xác nhận thanh toán — Căn ${b.apartmentCode}`,
            desc: `${b.ownerName || 'Cư dân'} đã đóng ${b.feeTypeName} (${b.feePeriodName})`,
            time: b.paymentProofUploadedAt ? formatDateTime(b.paymentProofUploadedAt) : '',
            path: `/fee-periods/${b.feePeriodId}`,
            highlight: true,
          }));
        const fbAlerts = feedbackList.map((f) => ({
          id: `fb-${f.id}`,
          title: `Phản ánh từ căn ${f.apartmentCode}: ${f.title}`,
          desc: `${f.username} vừa gửi phản ánh chờ xử lý`,
          time: f.createdAt ? formatDateTime(f.createdAt) : '',
          path: '/feedbacks',
        }));
        const userAlerts = pendingUsers.map((u) => ({
          id: `user-${u.id}`,
          title: `Tài khoản mới chờ duyệt: ${u.fullName || u.username}`,
          desc: `Căn hộ ${u.apartmentCode || '—'} (@${u.username})`,
          time: u.createdAt ? formatDateTime(u.createdAt) : '',
          path: '/users',
        }));
        setAlerts([...paymentAlerts, ...fbAlerts, ...userAlerts]);
      });
    }
  };

  useEffect(() => {
    loadAlerts();
    const timer = setInterval(loadAlerts, 15000);
    const onFocus = () => loadAlerts();
    window.addEventListener('focus', onFocus);
    window.addEventListener('bluemoon:refresh-alerts', onFocus);
    return () => {
      clearInterval(timer);
      window.removeEventListener('focus', onFocus);
      window.removeEventListener('bluemoon:refresh-alerts', onFocus);
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user?.role, location.pathname]);

  const handleMarkAllRead = async () => {
    try {
      await axiosClient.put('/user/my-notifications/read-all');
      loadAlerts();
    } catch {
      // bỏ qua nếu lỗi mạng tạm thời
    }
  };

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
          <Typography.Text strong style={{ color: 'var(--bm-text-primary)' }}>
            {displayName}
          </Typography.Text>
          <Typography.Text style={{ fontSize: 12, color: 'var(--bm-text-secondary)' }}>
            @{user?.username} · {ROLES[user?.role]?.label}
          </Typography.Text>
        </Flex>
      ),
    },
    { type: 'divider' },
    {
      key: 'edit-profile',
      icon: <UserIcon size={15} />,
      label: 'Thông tin cá nhân',
      onClick: () => setProfileOpen(true),
    },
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
    <div style={{ width: 380 }}>
      <Flex justify="space-between" align="center" style={{ marginBottom: 8 }}>
        <Typography.Text strong>Thông báo ({alerts.length})</Typography.Text>
        {user?.role === 'USER' && unreadNoticeCount > 0 && (
          <Button type="link" size="small" style={{ padding: 0 }} onClick={handleMarkAllRead}>
            Đánh dấu đã đọc
          </Button>
        )}
      </Flex>
      {alerts.length === 0 ? (
        <Typography.Text style={{ fontSize: 12.5, color: 'var(--bm-text-secondary)' }}>
          Không có thông báo mới. Hệ thống đang hoạt động ổn định.
        </Typography.Text>
      ) : (
        <Flex vertical gap={8} style={{ maxHeight: 340, overflowY: 'auto' }}>
          {alerts.slice(0, 20).map((a) => (
            <div
              key={a.id}
              onClick={() => navigate(a.path)}
              style={{
                padding: '8px 10px',
                borderRadius: 10,
                background: a.highlight ? 'rgba(22, 119, 255, 0.08)' : 'var(--bm-icon-cream)',
                border: a.highlight ? '1px solid rgba(22, 119, 255, 0.35)' : '1px solid var(--bm-gold-border)',
                cursor: 'pointer',
              }}
            >
              <Flex justify="space-between" align="flex-start" gap={8}>
                <Typography.Text strong style={{ fontSize: 12.5, color: 'var(--bm-text-primary)' }}>
                  {a.title}
                </Typography.Text>
                {a.time && (
                  <Typography.Text
                    style={{ fontSize: 11, color: 'var(--bm-text-secondary)', whiteSpace: 'nowrap', flexShrink: 0 }}
                  >
                    {a.time}
                  </Typography.Text>
                )}
              </Flex>
              <Typography.Text style={{ fontSize: 12, color: 'var(--bm-text-secondary)', display: 'block', marginTop: 2 }}>
                {a.desc}
              </Typography.Text>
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
      {/* Quỹ Đạo & Bụi Ánh Trăng (BlueMoon Celestial) */}
      <CelestialAmbientCanvas />

      {!isMobile ? (
        <Sider
          className="bm-sider"
          style={{ position: 'relative', zIndex: 2 }}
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

      <Layout className="bm-main-shell">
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
              <Typography.Title level={5} style={{ margin: '2px 0 0', color: 'var(--bm-text-primary)', fontWeight: 700 }}>
                {pageMeta.title}
              </Typography.Title>
            </Flex>
          </Flex>

          <Flex align="center" gap={12}>
            <Tooltip title={isDark ? 'Chuyển sang chế độ Sáng' : 'Chuyển sang chế độ Tối'}>
              <button
                type="button"
                className="bm-theme-toggle"
                onClick={toggleTheme}
                aria-label="Chuyển chế độ sáng tối"
              >
                {isDark ? <Sun size={15} color="#F3E5AB" /> : <Moon size={15} color="#8A6212" />}
                {!isMobile && <span>{isDark ? 'Sáng' : 'Tối'}</span>}
              </button>
            </Tooltip>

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
                  <Badge count={alerts.length} size="small" color="#EF4444" offset={[-2, 2]}>
                    <Bell size={18} color="var(--bm-text-secondary)" />
                  </Badge>
                }
              />
            </Popover>

            <Dropdown menu={{ items: userMenuItems }} trigger={['click']} placement="bottomRight">
              <div className="bm-header-user">
                <Avatar
                  size={36}
                  src={resolveImageUrl(user?.avatarUrl)}
                  style={{
                    background: 'linear-gradient(135deg, #0B1E38 0%, #14213D 100%)',
                    border: '2px solid #D4AF37',
                    color: '#F3E5AB',
                    fontWeight: 700,
                    fontSize: 13,
                  }}
                  icon={!user?.avatarUrl && !initials ? <UserIcon size={16} /> : undefined}
                >
                  {!user?.avatarUrl ? initials : null}
                </Avatar>
                {!isMobile && (
                  <Flex vertical style={{ lineHeight: 1.2 }}>
                    <Typography.Text strong style={{ fontSize: 13.5, color: 'var(--bm-text-primary)' }}>
                      {displayName}
                    </Typography.Text>
                    <Typography.Text style={{ fontSize: 11.5, color: 'var(--bm-role-accent)', fontWeight: 500 }}>
                      {ROLES[user?.role]?.label}
                      {user?.role === 'ADMIN' ? ' · General Manager' : ''}
                    </Typography.Text>
                  </Flex>
                )}
                <ChevronDown size={15} color="var(--bm-role-accent)" />
              </div>
            </Dropdown>
          </Flex>
        </Header>

        <Content style={{ margin: isMobile ? 14 : 24 }}>
          <div key={location.pathname} className="bm-page-enter">
            <ErrorBoundary key={location.pathname}>
              <Suspense fallback={<BlueMoonLoading />}>
                <Outlet />
              </Suspense>
            </ErrorBoundary>
          </div>
        </Content>
      </Layout>

      <ProfileModal open={profileOpen} onClose={() => setProfileOpen(false)} />
      <ChangePasswordModal open={passwordOpen} onClose={() => setPasswordOpen(false)} />
    </Layout>
  );
}

function HomeRedirect() {
  const { isAuthenticated, user } = useAuth();
  return <Navigate to={isAuthenticated ? homePathFor(user) : '/login'} replace />;
}

function AppShell() {
  const { isDark } = useThemeMode();
  return (
    <ConfigProvider locale={viVN} theme={buildBlueMoonTheme(isDark)} renderEmpty={() => <BlueMoonEmpty />}>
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

function App() {
  return (
    <ThemeProvider>
      <AppShell />
    </ThemeProvider>
  );
}

export default App;
