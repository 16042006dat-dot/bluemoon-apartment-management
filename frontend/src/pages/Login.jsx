import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Alert, Button, Card, Flex, Form, Input, Typography } from 'antd';
import { LockOutlined, UserOutlined } from '@ant-design/icons';
import { useAuth } from '../context/AuthContext';

/** Trang chủ theo vai trò sau khi đăng nhập. */
const HOME_PATHS = { ADMIN: '/dashboard', ACCOUNTANT: '/fee-periods', USER: '/my-apartment' };
export const homePathFor = (user) => HOME_PATHS[user?.role] || '/login';

function Login() {
  const { login, isAuthenticated, user } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);

  if (isAuthenticated) {
    return <Navigate to={homePathFor(user)} replace />;
  }

  const handleSubmit = async ({ username, password }) => {
    setError(null);
    setLoading(true);
    try {
      const loggedIn = await login(username.trim(), password);
      // Quay lại trang đang định vào trước khi bị chuyển sang Login (nếu có)
      navigate(location.state?.from || homePathFor(loggedIn), { replace: true });
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <Flex align="center" justify="center" style={{ minHeight: '100vh', background: '#f0f2f5' }}>
      <Card style={{ width: 380 }}>
        <Flex vertical align="center" style={{ marginBottom: 24 }}>
          <Typography.Title level={3} style={{ margin: 0 }}>
            BlueMoon
          </Typography.Title>
          <Typography.Text type="secondary">Đăng nhập hệ thống quản lý chung cư</Typography.Text>
        </Flex>

        {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}

        <Form layout="vertical" onFinish={handleSubmit} requiredMark={false}>
          <Form.Item name="username" label="Tên đăng nhập" rules={[{ required: true, message: 'Nhập tên đăng nhập' }]}>
            <Input prefix={<UserOutlined />} autoComplete="username" autoFocus />
          </Form.Item>
          <Form.Item name="password" label="Mật khẩu" rules={[{ required: true, message: 'Nhập mật khẩu' }]}>
            <Input.Password prefix={<LockOutlined />} autoComplete="current-password" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={loading}>
            Đăng nhập
          </Button>
        </Form>
        <Flex justify="space-between" style={{ marginTop: 16 }}>
          <Link to="/forgot-password">Quên mật khẩu?</Link>
          <Typography.Text>
            Chưa có tài khoản? <Link to="/register">Đăng ký</Link>
          </Typography.Text>
        </Flex>
      </Card>
    </Flex>
  );
}

export default Login;
