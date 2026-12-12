package com.bluemoon.backend.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Dữ liệu tự cập nhật thông tin cá nhân (họ tên, CCCD, giới tính, ảnh đại diện). */
public record ProfileUpdateRequest(
        @NotBlank(message = "Nhập họ tên")
        @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
        String fullName,

        @Pattern(regexp = "^$|^[0-9]{9,12}$", message = "Số CCCD/CMND phải gồm 9 đến 12 chữ số")
        @Size(max = 20, message = "Số CCCD/CMND tối đa 20 ký tự")
        String idCard,

        @Size(max = 10, message = "Giới tính tối đa 10 ký tự")
        String gender,

        @Size(max = 300_000, message = "Ảnh đại diện quá lớn, vui lòng chọn ảnh nhỏ hơn")
        String avatarUrl
) {}
