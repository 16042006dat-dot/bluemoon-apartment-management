import { useEffect, useState } from 'react';
import { App, Form, Input, Modal } from 'antd';
import axiosClient from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';

/** Modal tự cập nhật thông tin cá nhân (họ tên, email) của tài khoản đang đăng nhập. */
function ProfileModal({ open, onClose }) {
  const { message } = App.useApp();
  const { user, updateUser } = useAuth();
  const [form] = Form.useForm();
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (open && user) {
      form.setFieldsValue({
        username: user.username,
        fullName: user.fullName || '',
        email: user.email || '',
      });
    }
  }, [open, user, form]);

  const handleSave = async () => {
    const { fullName, email } = await form.validateFields();
    setSaving(true);
    try {
      const updated = await axiosClient.put('/auth/me', { fullName, email });
      updateUser(updated);
      message.success('Đã cập nhật thông tin cá nhân');
      onClose();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal
      title="Thông tin cá nhân"
      open={open}
      onOk={handleSave}
      onCancel={onClose}
      confirmLoading={saving}
      okText="Lưu thay đổi"
      cancelText="Hủy"
      destroyOnHidden
    >
      <Form form={form} layout="vertical">
        <Form.Item name="username" label="Tên đăng nhập">
          <Input disabled />
        </Form.Item>
        <Form.Item
          name="fullName"
          label="Họ và tên"
          rules={[{ required: true, message: 'Vui lòng nhập họ và tên' }]}
        >
          <Input maxLength={100} placeholder="Nhập họ tên" />
        </Form.Item>
        <Form.Item
          name="email"
          label="Email"
          rules={[{ type: 'email', message: 'Email không hợp lệ' }]}
        >
          <Input maxLength={100} placeholder="example@bluemoon.vn" />
        </Form.Item>
      </Form>
    </Modal>
  );
}

export default ProfileModal;
