import { useState } from 'react';
import { BrowserRouter, Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { App as AntApp, ConfigProvider, Layout, Menu, Typography } from 'antd';
import { BarChartOutlined, DollarOutlined, HomeOutlined } from '@ant-design/icons';
import viVN from 'antd/locale/vi_VN';
import dayjs from 'dayjs';
import 'dayjs/locale/vi';
import Apartments from './pages/Apartments';
import Payments from './pages/Payments';
import Statistics from './pages/Statistics';

dayjs.locale('vi');

const { Header, Sider, Content } = Layout;

const MENU_ITEMS = [
  { key: '/apartments', icon: <HomeOutlined />, label: 'Căn hộ' },
  { key: '/payments', icon: <DollarOutlined />, label: 'Thu phí' },
  { key: '/statistics', icon: <BarChartOutlined />, label: 'Thống kê' },
];

/** Khung giao diện: menu bên trái + nội dung trang bên phải. */
function MainLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const [collapsed, setCollapsed] = useState(false);

  const selectedKey = MENU_ITEMS.find((item) => location.pathname.startsWith(item.key))?.key;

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
          items={MENU_ITEMS}
          onClick={({ key }) => navigate(key)}
        />
      </Sider>
      <Layout>
        <Header style={{ background: '#fff', paddingInline: 24 }}>
          <Typography.Title level={4} style={{ margin: 0, lineHeight: '64px' }}>
            Quản lý chung cư BlueMoon
          </Typography.Title>
        </Header>
        <Content style={{ margin: 24 }}>
          <Routes>
            <Route path="/" element={<Navigate to="/apartments" replace />} />
            <Route path="/apartments" element={<Apartments />} />
            <Route path="/payments" element={<Payments />} />
            <Route path="/statistics" element={<Statistics />} />
            <Route path="*" element={<Navigate to="/apartments" replace />} />
          </Routes>
        </Content>
      </Layout>
    </Layout>
  );
}

function App() {
  return (
    <ConfigProvider locale={viVN}>
      <AntApp>
        <BrowserRouter>
          <MainLayout />
        </BrowserRouter>
      </AntApp>
    </ConfigProvider>
  );
}

export default App;
