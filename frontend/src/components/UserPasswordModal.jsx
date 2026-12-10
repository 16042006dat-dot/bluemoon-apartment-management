import { useEffect, useState } from 'react';
import { Alert, App, Button, Divider, Form, Input, Modal, Spin, Typography } from 'antd';
import axiosClient from '../api/axiosClient';
import { PASSWORD_RULES, confirmPasswordRules } from '../utils/constants';

/**
 * [ADMIN] Xem và đổi mật khẩu của 1 tài khoản (user = null thì đóng).
 * Mật khẩu chỉ được tải khi mở đúng tài khoản đó và xóa khỏi màn hình khi đóng.
 */
function UserPasswordModal({ user, onClose }) {
  const { message, modal } = App.useApp();
  const [form] = Form.useForm();
  const [password, setPassword] = useState(null);
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    setPassword(null);
    setError(null);
    form.resetFields();
    if (!user || user.role !== 'USER') return undefined;

    let cancelled = false; // đóng / đổi tài khoản trước khi có kết quả thì bỏ qua
    axiosClient
      .get(`/admin/users/${user.id}/password`)
      .then((res) => !cancelled && setPassword(res.password))
      .catch((err) => !cancelled && setError(err.message));
    return () => {
      cancelled = true;
    };
  }, [user, form]);

  const handleChange = async () => {
    const { newPassword } = await form.validateFields();
    const confirmed = await modal.confirm({
      title: `Đổi mật khẩu của ${user.username}?`,
      content: 'Mật khẩu cũ sẽ không dùng được nữa.',
      okText: 'Đổi mật khẩu',
      cancelText: 'Hủy',
    });
    if (!confirmed) return;

    setSaving(true);
    try {
      await axiosClient.put(`/admin/users/${user.id}/password`, { newPassword });
      message.success(`Đã đổi mật khẩu của ${user.username}`);
      onClose();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const renderCurrent = () => {
    if (user?.role !== 'USER') {
      return <Alert type="info" showIcon title="Chỉ xem được mật khẩu của cư dân, bạn vẫn có thể đặt mật khẩu mới." />;
    }
    if (error) return <Alert type="warning" showIcon title={error} />;
    if (password === null) return <Spin />;
    return (
      <Typography.Paragraph style={{ marginBottom: 0 }}>
        Mật khẩu hiện tại:{' '}
        <Typography.Text code copyable={{ text: password }}>
          {password}
        </Typography.Text>
      </Typography.Paragraph>
    );
  };

  return (
    <Modal
      title={`Mật khẩu của ${user?.username || ''}`}
      open={Boolean(user)}
      onCancel={onClose}
      footer={<Button onClick={onClose}>Đóng</Button>}
      forceRender
    >
      {renderCurrent()}
      <Divider titlePlacement="start">Đổi mật khẩu</Divider>
      <Form form={form} layout="vertical" requiredMark={false} onFinish={handleChange}>
        <Form.Item name="newPassword" label="Mật khẩu mới" rules={PASSWORD_RULES}>
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Form.Item
          name="confirm"
          label="Nhập lại mật khẩu mới"
          dependencies={['newPassword']}
          rules={confirmPasswordRules('newPassword')}
        >
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Button type="primary" danger htmlType="submit" loading={saving}>
          Đổi mật khẩu
        </Button>
      </Form>
    </Modal>
  );
}

export default UserPasswordModal;
