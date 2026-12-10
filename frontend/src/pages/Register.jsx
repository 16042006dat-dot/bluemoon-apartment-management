import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Alert, Button, Flex, Form, Input, Result, Space, Typography } from 'antd';
import { Home, KeyRound, Lock, Mail, User } from 'lucide-react';
import axiosClient from '../api/axiosClient';
import BlueMoonBackdrop from '../components/BlueMoonBackdrop';
import BlueMoonLogo from '../components/BlueMoonLogo';
import MoonOrbit3D from '../components/MoonOrbit3D';
import { PASSWORD_RULES, confirmPasswordRules } from '../utils/constants';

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
      if (err?.errorFields) return;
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
    <div className="bm-auth-shell">
      <BlueMoonBackdrop />

      <div className="bm-auth-container">
        <div className="bm-glass-card">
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
              <Flex vertical gap={4} style={{ marginBottom: 18 }}>
                <BlueMoonLogo variant="light" width={220} />
                <Typography.Title
                  level={3}
                  style={{ margin: '10px 0 0', color: '#061121', fontFamily: "'Playfair Display', Georgia, serif" }}
                >
                  Đăng ký cư dân
                </Typography.Title>
                <Typography.Text style={{ color: '#5C677D', fontSize: 13 }}>
                  Xác thực email bằng mã OTP và liên kết căn hộ của bạn
                </Typography.Text>
              </Flex>

              {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 14, borderRadius: 12 }} />}
              {info && !error && <Alert type="success" showIcon title={info} style={{ marginBottom: 14, borderRadius: 12 }} />}

              <Form form={form} layout="vertical" onFinish={handleSubmit} requiredMark={false}>
                <Form.Item
                  name="email"
                  label="Email"
                  rules={[
                    { required: true, message: 'Nhập email' },
                    { type: 'email', message: 'Email không hợp lệ' },
                  ]}
                >
                  <Input prefix={<Mail size={15} color="#8190A5" />} autoComplete="email" placeholder="ten@example.com" />
                </Form.Item>

                <Form.Item label="Mã OTP" required>
                  <Space.Compact style={{ width: '100%' }}>
                    <Form.Item
                      name="otp"
                      noStyle
                      rules={[{ required: true, pattern: /^\d{6}$/, message: 'Mã OTP gồm 6 chữ số' }]}
                    >
                      <Input prefix={<KeyRound size={15} color="#8190A5" />} maxLength={6} placeholder="6 chữ số" />
                    </Form.Item>
                    <Button onClick={handleSendOtp} loading={sending} disabled={countdown > 0}>
                      {countdown > 0 ? `Gửi lại (${countdown}s)` : 'Gửi mã'}
                    </Button>
                  </Space.Compact>
                </Form.Item>

                <Flex gap={12}>
                  <Form.Item
                    name="apartmentCode"
                    label="Mã căn hộ"
                    style={{ flex: 1 }}
                    rules={[{ required: true, message: 'Nhập mã căn hộ, vd A0101' }]}
                  >
                    <Input prefix={<Home size={15} color="#8190A5" />} placeholder="VD: A0101" />
                  </Form.Item>
                  <Form.Item name="fullName" label="Họ tên" style={{ flex: 1 }}>
                    <Input placeholder="Nguyễn Văn A" />
                  </Form.Item>
                </Flex>

                <Form.Item name="username" label="Tên đăng nhập" rules={[{ required: true, message: 'Nhập tên đăng nhập' }]}>
                  <Input prefix={<User size={15} color="#8190A5" />} autoComplete="username" />
                </Form.Item>

                <Form.Item
                  name="password"
                  label="Mật khẩu"
                  rules={PASSWORD_RULES}
                  extra="Ban quản lý có thể xem lại mật khẩu này, đừng dùng chung với tài khoản khác"
                >
                  <Input.Password prefix={<Lock size={15} color="#8190A5" />} autoComplete="new-password" />
                </Form.Item>

                <Form.Item
                  name="confirm"
                  label="Nhập lại mật khẩu"
                  dependencies={['password']}
                  rules={confirmPasswordRules('password')}
                >
                  <Input.Password prefix={<Lock size={15} color="#8190A5" />} autoComplete="new-password" />
                </Form.Item>

                <Button type="primary" htmlType="submit" block loading={submitting} style={{ height: 42, fontWeight: 600 }}>
                  Đăng ký tài khoản
                </Button>
              </Form>

              <Typography.Paragraph style={{ textAlign: 'center', marginTop: 14, marginBottom: 0 }}>
                Đã có tài khoản? <Link to="/login">Đăng nhập</Link>
              </Typography.Paragraph>
            </>
          )}
        </div>

        <div className="bm-auth-hero">
          <MoonOrbit3D size={250} interactive />
          <Typography.Title level={2} className="bm-auth-hero-title">
            Cổng cư dân BlueMoon
          </Typography.Title>
          <Typography.Text className="bm-auth-hero-sub">
            Tra cứu hóa đơn, lịch sử thanh toán, nhân khẩu và phương tiện gửi xe minh bạch mọi lúc, mọi nơi.
          </Typography.Text>
        </div>
      </div>
    </div>
  );
}

export default Register;
