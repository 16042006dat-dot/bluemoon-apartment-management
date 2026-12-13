/**
 * Kiểm tra hợp lệ form Ant Design an toàn.
 * Khi có trường nhập thiếu hoặc sai định dạng, hiển thị cảnh báo gọn và trả về null thay vì ném lỗi chưa bắt.
 */
export async function validateForm(form, messageApi) {
  try {
    return await form.validateFields();
  } catch (err) {
    const firstMsg = err?.errorFields?.[0]?.errors?.[0];
    if (messageApi && firstMsg) {
      messageApi.warning(firstMsg);
    }
    return null;
  }
}
