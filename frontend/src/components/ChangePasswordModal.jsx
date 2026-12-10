import { useState } from 'react';
import { Alert, App, Form, Input, Modal } from 'antd';
import axiosClient from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';
import { PASSWORD_RULES, confirmPasswordRules } from '../utils/constants';

/** Tự đổi mật khẩu của tài khoản đang đăng nhập. */
function ChangePasswordModal({ open, onClose }) {
  const { message, modal } = App.useApp();
  const { user } = useAuth();
  const [form] = Form.useForm();
  const [saving, setSaving] = useState(false);

  const close = () => {
    form.resetFields();
    onClose();
  };

  const handleSave = async () => {
    const { currentPassword, newPassword } = await form.validateFields();
    const confirmed = await modal.confirm({
      title: 'Bạn chắc chắn muốn đổi mật khẩu?',
      content: 'Lần đăng nhập sau phải dùng mật khẩu mới.',
      okText: 'Đổi mật khẩu',
      cancelText: 'Hủy',
    });
    if (!confirmed) return;

    setSaving(true);
    try {
      await axiosClient.put('/auth/password', { currentPassword, newPassword });
      message.success('Đã đổi mật khẩu');
      close();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal
      title="Đổi mật khẩu"
      open={open}
      onOk={handleSave}
      onCancel={close}
      confirmLoading={saving}
      okText="Đổi mật khẩu"
      cancelText="Hủy"
      forceRender
    >
      {user?.role === 'USER' && (
        <Alert
          type="info"
          showIcon
          title="Ban quản lý có thể xem lại mật khẩu của cư dân. Đừng dùng chung mật khẩu với Gmail, ngân hàng..."
          style={{ marginBottom: 16 }}
        />
      )}
      <Form form={form} layout="vertical" requiredMark={false}>
        <Form.Item
          name="currentPassword"
          label="Mật khẩu hiện tại"
          rules={[{ required: true, message: 'Nhập mật khẩu hiện tại' }]}
        >
          <Input.Password autoComplete="current-password" />
        </Form.Item>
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
      </Form>
    </Modal>
  );
}

export default ChangePasswordModal;
