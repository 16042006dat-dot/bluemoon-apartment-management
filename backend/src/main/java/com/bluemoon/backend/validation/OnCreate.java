package com.bluemoon.backend.validation;

/**
 * Nhóm validation chỉ áp dụng khi THÊM MỚI (vd: kiểm tra mã căn hộ chưa tồn tại).
 * Khi sửa thì không kiểm tra nhóm này, vì mã cũ của chính căn hộ đó đã có trong DB.
 */
public interface OnCreate {
}
