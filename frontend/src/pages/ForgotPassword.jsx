import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Alert, App, Button, Flex, Form, Input, Space, Typography } from 'antd';
import { KeyRound, Lock, Mail } from 'lucide-react';
import axiosClient from '../api/axiosClient';
import BlueMoonBackdrop from '../components/BlueMoonBackdrop';
import BlueMoonLogo from '../components/BlueMoonLogo';
import MoonOrbit3D from '../components/MoonOrbit3D';

/**
 * Trang quên mật khẩu: gửi OTP tới email đã đăng ký và đặt lại mật khẩu mới.
 */
function ForgotPassword() {
  const { message } = App.useApp();
  const navigate = useNavigate();
  const [form] = Form.useForm();
  const [sendingOtp, setSendingOtp] = useState(false);
  const [cooldown, setCooldown] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (cooldown <= 0) return undefined;
    const timer = setTimeout(() => setCooldown((c) => c - 1), 1000);
    return () => clearTimeout(timer);
  }, [cooldown]);

  const handleSendOtp = async () => {
    setError(null);
    let email;
    try {
      ({ email } = await form.validateFields(['email']));
    } catch {
      return;
    }
    setSendingOtp(true);
    try {
      const res = await axiosClient.post('/auth/forgot-password/send-otp', { email: email.trim() });
      message.success(res?.message || 'Đã gửi mã OTP tới email của bạn');
      setCooldown(60);
    } catch (err) {
      setError(err.message);
    } finally {
      setSendingOtp(false);
    }
  };

  const handleSubmit = async (values) => {
    setError(null);
    setSubmitting(true);
    try {
      const res = await axiosClient.post('/auth/forgot-password/reset', {
        email: values.email.trim(),
        otp: values.otp.trim(),
        newPassword: values.newPassword,
      });
      message.success(res?.message || 'Đặt lại mật khẩu thành công');
      navigate('/login', { replace: true });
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
          <Flex vertical gap={6} style={{ marginBottom: 20 }}>
            <BlueMoonLogo variant="light" width={225} />
            <Typography.Title
              level={3}
              style={{ margin: '12px 0 0', color: '#061121', fontFamily: "'Playfair Display', Georgia, serif" }}
            >
              Quên mật khẩu
            </Typography.Title>
            <Typography.Text style={{ color: '#5C677D', fontSize: 13.5 }}>
              Nhận mã OTP qua email để đặt lại mật khẩu an toàn
            </Typography.Text>
          </Flex>

          {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16, borderRadius: 12 }} />}

          <Form form={form} layout="vertical" onFinish={handleSubmit} requiredMark={false} size="large">
            <Form.Item
              name="email"
              label="Email tài khoản"
              rules={[
                { required: true, message: 'Nhập email đã đăng ký' },
                { type: 'email', message: 'Email không hợp lệ' },
              ]}
            >
              <Space.Compact style={{ width: '100%' }}>
                <Input prefix={<Mail size={16} color="#8190A5" />} placeholder="ten@example.com" />
                <Button onClick={handleSendOtp} loading={sendingOtp} disabled={cooldown > 0}>
                  {cooldown > 0 ? `${cooldown}s` : 'Gửi OTP'}
                </Button>
              </Space.Compact>
            </Form.Item>

            <Form.Item
              name="otp"
              label="Mã OTP (6 chữ số)"
              rules={[
                { required: true, message: 'Nhập mã OTP từ email' },
                { pattern: /^[0-9]{6}$/, message: 'Mã OTP gồm đúng 6 chữ số' },
              ]}
            >
              <Input prefix={<KeyRound size={16} color="#8190A5" />} maxLength={6} placeholder="Nhập 6 chữ số" />
            </Form.Item>

            <Form.Item
              name="newPassword"
              label="Mật khẩu mới"
              extra="Tối thiểu 8 ký tự, gồm chữ hoa, chữ thường và chữ số"
              rules={[
                { required: true, message: 'Nhập mật khẩu mới' },
                { min: 8, message: 'Mật khẩu mới tối thiểu 8 ký tự' },
              ]}
            >
              <Input.Password prefix={<Lock size={16} color="#8190A5" />} autoComplete="new-password" />
            </Form.Item>

            <Form.Item
              name="confirmPassword"
              label="Nhập lại mật khẩu mới"
              dependencies={['newPassword']}
              rules={[
                { required: true, message: 'Nhập lại mật khẩu mới' },
                ({ getFieldValue }) => ({
                  validator(_, value) {
                    if (!value || getFieldValue('newPassword') === value) {
                      return Promise.resolve();
                    }
                    return Promise.reject(new Error('Mật khẩu nhập lại không khớp'));
                  },
                }),
              ]}
            >
              <Input.Password prefix={<Lock size={16} color="#8190A5" />} autoComplete="new-password" />
            </Form.Item>

            <Button type="primary" htmlType="submit" block loading={submitting} style={{ height: 44, fontWeight: 600 }}>
              Đặt lại mật khẩu
            </Button>
          </Form>

          <Typography.Paragraph style={{ textAlign: 'center', marginTop: 18, marginBottom: 0 }}>
            Nhớ mật khẩu rồi? <Link to="/login">Quay lại đăng nhập</Link>
          </Typography.Paragraph>
        </div>

        <div className="bm-auth-hero">
          <MoonOrbit3D size={250} interactive />
          <Typography.Title level={2} className="bm-auth-hero-title">
            Khôi phục truy cập
          </Typography.Title>
          <Typography.Text className="bm-auth-hero-sub">
            Smart Living – Better Management. Xác thực hai lớp qua mã OTP bảo vệ tài khoản cư dân và ban quản trị.
          </Typography.Text>
        </div>
      </div>
    </div>
  );
}

export default ForgotPassword;
