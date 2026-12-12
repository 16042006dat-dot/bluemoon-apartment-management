import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Alert, Button, Checkbox, Flex, Form, Input, Typography } from 'antd';
import { Lock, Moon, User } from 'lucide-react';
import BlueMoonBackdrop from '../components/BlueMoonBackdrop';
import BlueMoonLogo from '../components/BlueMoonLogo';
import MoonOrbit3D from '../components/MoonOrbit3D';
import { useAuth } from '../context/AuthContext';

/** Trang chủ theo vai trò sau khi đăng nhập. */
const HOME_PATHS = { ADMIN: '/dashboard', ACCOUNTANT: '/fee-periods', USER: '/my-apartment' };
export const homePathFor = (user) => HOME_PATHS[user?.role] || '/login';

const REMEMBER_KEY = 'bluemoon_remember_username';

function Login() {
  const { login, isAuthenticated, user } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);

  if (isAuthenticated) {
    return <Navigate to={homePathFor(user)} replace />;
  }

  const savedUsername = localStorage.getItem(REMEMBER_KEY) || '';

  const handleSubmit = async ({ username, password, remember }) => {
    setError(null);
    setLoading(true);
    try {
      const cleanUser = username.trim();
      if (remember) {
        localStorage.setItem(REMEMBER_KEY, cleanUser);
      } else {
        localStorage.removeItem(REMEMBER_KEY);
      }
      const loggedIn = await login(cleanUser, password);
      navigate(location.state?.from || homePathFor(loggedIn), { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="bm-auth-shell">
      <BlueMoonBackdrop />

      <div className="bm-auth-container">
        <div className="bm-glass-card">
          <Flex vertical gap={6} style={{ marginBottom: 24 }}>
            <BlueMoonLogo variant="light" width={235} />
            <Typography.Title
              level={3}
              style={{
                margin: '14px 0 0',
                color: '#061121',
                fontFamily: "'Playfair Display', Georgia, serif",
              }}
            >
              Welcome to BlueMoon
            </Typography.Title>
            <Typography.Text style={{ color: '#5C677D', fontSize: 13.5 }}>
              Hệ thống quản lý chung cư cao cấp thông minh
            </Typography.Text>
          </Flex>

          {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16, borderRadius: 12 }} />}

          <Form
            layout="vertical"
            onFinish={handleSubmit}
            requiredMark={false}
            initialValues={{ username: savedUsername, remember: Boolean(savedUsername) }}
            size="large"
          >
            <Form.Item
              name="username"
              label={<span style={{ fontWeight: 500, color: '#172B4D' }}>Tên đăng nhập</span>}
              rules={[{ required: true, message: 'Vui lòng nhập tên đăng nhập' }]}
            >
              <Input
                prefix={<User size={16} color="#8190A5" />}
                placeholder="Nhập tên đăng nhập"
                autoComplete="username"
                autoFocus
              />
            </Form.Item>

            <Form.Item
              name="password"
              label={<span style={{ fontWeight: 500, color: '#172B4D' }}>Mật khẩu</span>}
              rules={[{ required: true, message: 'Vui lòng nhập mật khẩu' }]}
            >
              <Input.Password
                prefix={<Lock size={16} color="#8190A5" />}
                placeholder="Nhập mật khẩu"
                autoComplete="current-password"
              />
            </Form.Item>

            <Flex justify="space-between" align="center" style={{ marginBottom: 20 }}>
              <Form.Item name="remember" valuePropName="checked" noStyle>
                <Checkbox style={{ color: '#526075' }}>Ghi nhớ đăng nhập</Checkbox>
              </Form.Item>
              <Link to="/forgot-password" style={{ fontWeight: 500, fontSize: 13.5 }}>
                Quên mật khẩu?
              </Link>
            </Flex>

            <Button
              type="primary"
              htmlType="submit"
              block
              loading={loading}
              icon={loading ? <Moon size={16} /> : undefined}
              style={{ height: 46, fontWeight: 600, borderRadius: 12 }}
            >
              {loading ? 'Đang đăng nhập...' : 'Đăng nhập'}
            </Button>
          </Form>

          <Typography.Paragraph style={{ textAlign: 'center', marginTop: 20, marginBottom: 0, color: '#526075' }}>
            Cư dân chưa có tài khoản?{' '}
            <Link to="/register" style={{ fontWeight: 600 }}>
              Đăng ký ngay
            </Link>
          </Typography.Paragraph>
        </div>

        <div className="bm-auth-hero">
          <MoonOrbit3D size={260} interactive />
          <Typography.Title level={2} className="bm-auth-hero-title">
            BlueMoon Residence
          </Typography.Title>
          <Typography.Text className="bm-auth-hero-sub">
            Smart Living – Better Management. Nền tảng quản lý căn hộ, nhân khẩu, phương tiện và tài chính minh bạch,
            hiện đại dành cho Ban quản trị và Cư dân.
          </Typography.Text>
        </div>
      </div>
    </div>
  );
}

export default Login;
