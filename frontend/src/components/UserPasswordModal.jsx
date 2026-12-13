import { useEffect, useState } from 'react';
import { App, Button, Form, Input, Modal } from 'antd';
import axiosClient from '../api/axiosClient';
import { PASSWORD_RULES, confirmPasswordRules } from '../utils/constants';
import { validateForm } from '../utils/form';

/** [ADMIN] Đặt lại mật khẩu cho tài khoản kế toán (user = null thì đóng). Mật khẩu cư dân Admin không đổi được. */
function UserPasswordModal({ user, onClose }) {
  const { message, modal } = App.useApp();
  const [form] = Form.useForm();
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    form.resetFields();
  }, [user, form]);

  const handleChange = async () => {
    const values = await validateForm(form, message);
    if (!values) return;
    const { newPassword } = values;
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

  return (
    <Modal
      title={`Đặt lại mật khẩu của ${user?.username || ''}`}
      open={Boolean(user)}
      onCancel={onClose}
      footer={<Button onClick={onClose}>Đóng</Button>}
      forceRender
    >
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
