import { useEffect, useRef, useState } from 'react';
import { App, Avatar, Button, Divider, Flex, Form, Input, Modal, Select, Space, Typography } from 'antd';
import { CameraOutlined, DeleteOutlined, MailOutlined, SafetyCertificateOutlined, UserOutlined } from '@ant-design/icons';
import axiosClient, { resolveImageUrl } from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';
import { validateForm } from '../utils/form';

const GENDER_OPTIONS = [
  { value: 'Nam', label: 'Nam' },
  { value: 'Nữ', label: 'Nữ' },
  { value: 'Khác', label: 'Khác' },
];

/** Modal cập nhật thông tin cá nhân (ảnh đại diện lưu trên máy chủ, họ tên, CCCD, giới tính) và đổi email bằng OTP. */
function ProfileModal({ open, onClose }) {
  const { message } = App.useApp();
  const { user, updateUser } = useAuth();
  const [form] = Form.useForm();
  const fileInputRef = useRef(null);

  const [uploadingAvatar, setUploadingAvatar] = useState(false);
  const [saving, setSaving] = useState(false);

  // Trạng thái khung đổi email bằng OTP
  const [changingEmail, setChangingEmail] = useState(false);
  const [newEmail, setNewEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [otpSent, setOtpSent] = useState(false);
  const [sendingOtp, setSendingOtp] = useState(false);
  const [confirmingEmail, setConfirmingEmail] = useState(false);
  const [cooldown, setCooldown] = useState(0);

  useEffect(() => {
    if (open && user) {
      form.setFieldsValue({
        username: user.username,
        fullName: user.fullName || '',
        idCard: user.idCard || '',
        gender: user.gender || undefined,
      });
      setChangingEmail(false);
      setNewEmail('');
      setOtp('');
      setOtpSent(false);
    }
  }, [open, user, form]);

  useEffect(() => {
    if (cooldown <= 0) return undefined;
    const t = setTimeout(() => setCooldown((c) => c - 1), 1000);
    return () => clearTimeout(t);
  }, [cooldown]);

  const handleAvatarFile = async (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    if (!file.type.startsWith('image/')) {
      message.error('Vui lòng chọn file ảnh (JPG, PNG, WebP...)');
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      message.error('Dung lượng ảnh tối đa là 5MB');
      return;
    }
    const formData = new FormData();
    formData.append('file', file);
    setUploadingAvatar(true);
    try {
      const updated = await axiosClient.post('/auth/me/avatar', formData);
      updateUser(updated);
      message.success('Đã cập nhật ảnh đại diện');
    } catch (err) {
      message.error(err.message);
    } finally {
      setUploadingAvatar(false);
    }
  };

  const handleDeleteAvatar = async () => {
    setUploadingAvatar(true);
    try {
      const updated = await axiosClient.delete('/auth/me/avatar');
      updateUser(updated);
      message.success('Đã xóa ảnh đại diện');
    } catch (err) {
      message.error(err.message);
    } finally {
      setUploadingAvatar(false);
    }
  };

  const handleSave = async () => {
    const values = await validateForm(form, message);
    if (!values) return;
    const { fullName, idCard, gender } = values;
    setSaving(true);
    try {
      const updated = await axiosClient.put('/auth/me', {
        fullName,
        idCard: idCard || '',
        gender: gender || null,
      });
      updateUser(updated);
      message.success('Đã cập nhật thông tin cá nhân');
      onClose();
    } catch (err) {
      message.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleSendEmailOtp = async () => {
    const cleaned = newEmail.trim();
    if (!cleaned || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(cleaned)) {
      message.warning('Vui lòng nhập đúng định dạng email mới');
      return;
    }
    setSendingOtp(true);
    try {
      const res = await axiosClient.post('/auth/me/email/send-otp', { email: cleaned });
      message.success(res.message || 'Đã gửi mã OTP tới email mới');
      setOtpSent(true);
      setCooldown(60);
    } catch (err) {
      message.error(err.message);
    } finally {
      setSendingOtp(false);
    }
  };

  const handleConfirmChangeEmail = async () => {
    if (!/^\d{6}$/.test(otp.trim())) {
      message.warning('Vui lòng nhập đủ 6 chữ số mã OTP');
      return;
    }
    setConfirmingEmail(true);
    try {
      const updated = await axiosClient.put('/auth/me/email', {
        email: newEmail.trim(),
        otp: otp.trim(),
      });
      updateUser(updated);
      message.success('Đã đổi email thành công');
      setChangingEmail(false);
      setNewEmail('');
      setOtp('');
      setOtpSent(false);
    } catch (err) {
      message.error(err.message);
    } finally {
      setConfirmingEmail(false);
    }
  };

  const isResident = user?.role === 'USER';
  const avatarSrc = resolveImageUrl(user?.avatarUrl);

  return (
    <Modal
      title="Thông tin cá nhân"
      open={open}
      onOk={handleSave}
      onCancel={onClose}
      confirmLoading={saving}
      okText="Lưu thay đổi"
      cancelText="Hủy"
      width={520}
      destroyOnHidden
    >
      {/* Khu vực ảnh đại diện */}
      <Flex align="center" gap={16} style={{ marginBottom: 18 }}>
        <Avatar
          size={72}
          src={avatarSrc}
          icon={!avatarSrc ? <UserOutlined /> : undefined}
          style={{ flexShrink: 0, backgroundColor: '#1677ff' }}
        />
        <Flex vertical gap={6}>
          <Typography.Text strong>Ảnh đại diện</Typography.Text>
          <Space size="small">
            <Button
              size="small"
              icon={<CameraOutlined />}
              loading={uploadingAvatar}
              onClick={() => fileInputRef.current?.click()}
            >
              Chọn ảnh
            </Button>
            {user?.avatarUrl && (
              <Button size="small" danger icon={<DeleteOutlined />} loading={uploadingAvatar} onClick={handleDeleteAvatar}>
                Xóa ảnh
              </Button>
            )}
          </Space>
          <Typography.Text type="secondary" style={{ fontSize: 12 }}>
            Hỗ trợ JPG, PNG, WebP (tối đa 5MB), lưu trực tiếp vào thư mục ảnh.
          </Typography.Text>
          <input
            ref={fileInputRef}
            type="file"
            accept="image/*"
            style={{ display: 'none' }}
            onChange={handleAvatarFile}
          />
        </Flex>
      </Flex>

      <Form form={form} layout="vertical">
        <Form.Item name="username" label="Tên đăng nhập">
          <Input disabled />
        </Form.Item>

        <Form.Item
          name="fullName"
          label="Họ và tên"
          rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập họ và tên' }]}
        >
          <Input maxLength={100} placeholder="Nhập họ tên" />
        </Form.Item>

        <Flex gap={12}>
          <Form.Item
            name="idCard"
            label="Số CCCD / CMND"
            style={{ flex: 1 }}
            rules={[{ pattern: /^$|^[0-9]{9,12}$/, message: 'CCCD/CMND gồm 9-12 chữ số' }]}
            extra={isResident ? 'Tự động đồng bộ với hồ sơ nhân khẩu bên Ban quản trị' : undefined}
          >
            <Input maxLength={20} placeholder="VD: 001204012345" />
          </Form.Item>

          <Form.Item name="gender" label="Giới tính" style={{ width: 150 }}>
            <Select allowClear placeholder="Chọn giới tính" options={GENDER_OPTIONS} />
          </Form.Item>
        </Flex>

        {/* Email hiện tại & nút Đổi email có xác thực OTP */}
        <Form.Item label="Email" style={{ marginBottom: changingEmail ? 10 : 0 }}>
          <Flex gap={8}>
            <Input value={user?.email || 'Chưa cập nhật'} disabled prefix={<MailOutlined />} />
            <Button
              onClick={() => {
                setChangingEmail((prev) => !prev);
                setOtp('');
                setOtpSent(false);
              }}
            >
              {changingEmail ? 'Đóng' : 'Đổi email'}
            </Button>
          </Flex>
        </Form.Item>
      </Form>

      {changingEmail && (
        <div
          style={{
            padding: 14,
            borderRadius: 10,
            background: 'var(--bm-icon-cream, #fafafa)',
            border: '1px solid var(--bm-gold-border, #d9d9d9)',
            marginTop: 4,
          }}
        >
          <Typography.Text strong style={{ display: 'block', marginBottom: 8 }}>
            Đổi email mới (xác thực qua mã OTP)
          </Typography.Text>
          <Flex gap={8} style={{ marginBottom: 10 }}>
            <Input
              placeholder="Nhập địa chỉ email mới"
              value={newEmail}
              onChange={(e) => setNewEmail(e.target.value)}
              prefix={<MailOutlined />}
            />
            <Button
              type="primary"
              ghost
              loading={sendingOtp}
              disabled={cooldown > 0}
              onClick={handleSendEmailOtp}
            >
              {cooldown > 0 ? `Gửi lại (${cooldown}s)` : 'Gửi mã OTP'}
            </Button>
          </Flex>

          {otpSent && (
            <>
              <Divider style={{ margin: '10px 0' }} />
              <Flex gap={8}>
                <Input
                  placeholder="Nhập mã OTP 6 số gửi tới email mới"
                  maxLength={6}
                  value={otp}
                  onChange={(e) => setOtp(e.target.value.replace(/\D/g, ''))}
                  prefix={<SafetyCertificateOutlined />}
                />
                <Button type="primary" loading={confirmingEmail} onClick={handleConfirmChangeEmail}>
                  Xác nhận đổi email
                </Button>
              </Flex>
            </>
          )}
        </div>
      )}
    </Modal>
  );
}

export default ProfileModal;
