import { useState } from 'react';
import { App, Form, Input, Modal } from 'antd';
import axiosClient from '../api/axiosClient';
import { PASSWORD_RULES, confirmPasswordRules } from '../utils/constants';
import { validateForm } from '../utils/form';

/** Tự đổi mật khẩu của tài khoản đang đăng nhập. */
function ChangePasswordModal({ open, onClose }) {
  const { message, modal } = App.useApp();
  const [form] = Form.useForm();
  const [saving, setSaving] = useState(false);

  const close = () => {
    form.resetFields();
    onClose();
  };

  const handleSave = async () => {
    const values = await validateForm(form, message);
    if (!values) return;
    const { currentPassword, newPassword } = values;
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
