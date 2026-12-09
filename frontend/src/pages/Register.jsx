import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Alert, Button, Card, Flex, Form, Input, Result, Space, Typography } from 'antd';
import { HomeOutlined, LockOutlined, MailOutlined, SafetyOutlined, UserOutlined } from '@ant-design/icons';
import axiosClient from '../api/axiosClient';

const RESEND_SECONDS = 60;

/**
 * Cư dân tự đăng ký: nhập email -> nhận mã OTP qua Gmail -> nhập mã + thông tin tài khoản.
 * Tài khoản mới phải chờ Ban quản lý duyệt mới đăng nhập được.
 */
function Register() {
  const [form] = Form.useForm();
  const [error, setError] = useState(null);
  const [info, setInfo] = useState(null);
  const [sending, setSending] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [countdown, setCountdown] = useState(0);
  const [done, setDone] = useState(false);

  useEffect(() => {
    if (countdown <= 0) return undefined;
    const timer = setTimeout(() => setCountdown((s) => s - 1), 1000);
    return () => clearTimeout(timer);
  }, [countdown]);

  const handleSendOtp = async () => {
    setError(null);
    setInfo(null);
    try {
      const { email } = await form.validateFields(['email']);
      setSending(true);
      const res = await axiosClient.post('/auth/register/send-otp', { email: email.trim() });
      setInfo(res.message);
      setCountdown(RESEND_SECONDS);
    } catch (err) {
      if (err?.errorFields) return; // lỗi validate của form, antd đã hiển thị
      setError(err.message);
    } finally {
      setSending(false);
    }
  };

  const handleSubmit = async (values) => {
    setError(null);
    setSubmitting(true);
    try {
      await axiosClient.post('/auth/register', {
        username: values.username.trim(),
        password: values.password,
        fullName: values.fullName?.trim(),
        email: values.email.trim(),
        otp: values.otp.trim(),
        apartmentCode: values.apartmentCode.trim().toUpperCase(),
      });
      setDone(true);
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Flex align="center" justify="center" style={{ minHeight: '100vh', background: '#f0f2f5', padding: 16 }}>
      <Card style={{ width: 420 }}>
        {done ? (
          <Result
            status="success"
            title="Đăng ký thành công"
            subTitle="Tài khoản đang chờ Ban quản lý duyệt. Sau khi được duyệt bạn có thể đăng nhập."
            extra={
              <Link to="/login">
                <Button type="primary">Về trang đăng nhập</Button>
              </Link>
            }
          />
        ) : (
          <>
            <Flex vertical align="center" style={{ marginBottom: 24 }}>
              <Typography.Title level={3} style={{ margin: 0 }}>
                Đăng ký cư dân
              </Typography.Title>
              <Typography.Text type="secondary">Xác thực email bằng mã OTP</Typography.Text>
            </Flex>

            {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
            {info && !error && <Alert type="success" showIcon title={info} style={{ marginBottom: 16 }} />}

            <Form form={form} layout="vertical" onFinish={handleSubmit} requiredMark={false}>
              <Form.Item
                name="email"
                label="Email"
                rules={[
                  { required: true, message: 'Nhập email' },
                  { type: 'email', message: 'Email không hợp lệ' },
                ]}
              >
                <Input prefix={<MailOutlined />} autoComplete="email" />
              </Form.Item>

              <Form.Item label="Mã OTP" required>
                <Space.Compact style={{ width: '100%' }}>
                  <Form.Item
                    name="otp"
                    noStyle
                    rules={[{ required: true, pattern: /^\d{6}$/, message: 'Mã OTP gồm 6 chữ số' }]}
                  >
                    <Input prefix={<SafetyOutlined />} maxLength={6} placeholder="6 chữ số" />
                  </Form.Item>
                  <Button onClick={handleSendOtp} loading={sending} disabled={countdown > 0}>
                    {countdown > 0 ? `Gửi lại (${countdown}s)` : 'Gửi mã'}
                  </Button>
                </Space.Compact>
              </Form.Item>

              <Form.Item
                name="apartmentCode"
                label="Mã căn hộ"
                rules={[{ required: true, message: 'Nhập mã căn hộ, vd A1203' }]}
              >
                <Input prefix={<HomeOutlined />} placeholder="VD: A1203" />
              </Form.Item>
              <Form.Item name="fullName" label="Họ tên">
                <Input />
              </Form.Item>
              <Form.Item name="username" label="Tên đăng nhập" rules={[{ required: true, message: 'Nhập tên đăng nhập' }]}>
                <Input prefix={<UserOutlined />} autoComplete="username" />
              </Form.Item>
              <Form.Item
                name="password"
                label="Mật khẩu"
                rules={[
                  { required: true, message: 'Nhập mật khẩu' },
                  {
                    pattern: /^(?=.*\p{L})(?=.*\d).{8,}$/u,
                    message: 'Mật khẩu tối thiểu 8 ký tự, gồm cả chữ và số',
                  },
                ]}
              >
                <Input.Password prefix={<LockOutlined />} autoComplete="new-password" />
              </Form.Item>
              <Form.Item
                name="confirm"
                label="Nhập lại mật khẩu"
                dependencies={['password']}
                rules={[
                  { required: true, message: 'Nhập lại mật khẩu' },
                  ({ getFieldValue }) => ({
                    validator: (_, value) =>
                      !value || value === getFieldValue('password')
                        ? Promise.resolve()
                        : Promise.reject(new Error('Mật khẩu nhập lại không khớp')),
                  }),
                ]}
              >
                <Input.Password prefix={<LockOutlined />} autoComplete="new-password" />
              </Form.Item>

              <Button type="primary" htmlType="submit" block loading={submitting}>
                Đăng ký
              </Button>
            </Form>
            <Typography.Paragraph style={{ textAlign: 'center', marginTop: 16, marginBottom: 0 }}>
              Đã có tài khoản? <Link to="/login">Đăng nhập</Link>
            </Typography.Paragraph>
          </>
        )}
      </Card>
    </Flex>
  );
}

export default Register;
