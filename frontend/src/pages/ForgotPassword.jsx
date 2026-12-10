import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Alert, App, Button, Card, Flex, Form, Input, Space, Typography } from 'antd';
import { KeyOutlined, LockOutlined, MailOutlined } from '@ant-design/icons';
import axiosClient from '../api/axiosClient';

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
    <Flex align="center" justify="center" style={{ minHeight: '100vh', background: '#f0f2f5', padding: 16 }}>
      <Card style={{ width: 420 }}>
        <Flex vertical align="center" style={{ marginBottom: 20 }}>
          <Typography.Title level={3} style={{ margin: 0 }}>
            Quên mật khẩu
          </Typography.Title>
          <Typography.Text type="secondary">Nhận mã OTP qua email để đặt lại mật khẩu</Typography.Text>
        </Flex>

        {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}

        <Form form={form} layout="vertical" onFinish={handleSubmit} requiredMark={false}>
          <Form.Item
            name="email"
            label="Email tài khoản"
            rules={[
              { required: true, message: 'Nhập email đã đăng ký' },
              { type: 'email', message: 'Email không hợp lệ' },
            ]}
          >
            <Space.Compact style={{ width: '100%' }}>
              <Input prefix={<MailOutlined />} placeholder="ten@example.com" />
              <Button onClick={handleSendOtp} loading={sendingOtp} disabled={cooldown > 0}>
                {cooldown > 0 ? `Gửi lại (${cooldown}s)` : 'Gửi OTP'}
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
            <Input prefix={<KeyOutlined />} maxLength={6} placeholder="Nhập 6 chữ số" />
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
            <Input.Password prefix={<LockOutlined />} autoComplete="new-password" />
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
            <Input.Password prefix={<LockOutlined />} autoComplete="new-password" />
          </Form.Item>

          <Button type="primary" htmlType="submit" block loading={submitting}>
            Đặt lại mật khẩu
          </Button>
        </Form>

        <Typography.Paragraph style={{ textAlign: 'center', marginTop: 16, marginBottom: 0 }}>
          Nhớ mật khẩu rồi? <Link to="/login">Quay lại đăng nhập</Link>
        </Typography.Paragraph>
      </Card>
    </Flex>
  );
}

export default ForgotPassword;
