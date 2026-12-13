package com.bluemoon.backend.dto.resident;

import com.bluemoon.backend.enums.ResidentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Thêm nhân khẩu vào căn hộ. */
public record ResidentCreateRequest(
        @NotNull(message = "Phải chọn căn hộ")
        Long apartmentId,

        @NotBlank(message = "Họ tên không được để trống")
        @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
        String fullName,

        @Size(max = 10, message = "Giới tính tối đa 10 ký tự")
        String gender,

        @Past(message = "Ngày sinh phải trước ngày hôm nay")
        LocalDate dob,

        @Pattern(regexp = "^([0-9]{9}|[0-9]{12})?$", message = "Số CCCD/CMND gồm 9 hoặc 12 chữ số")
        String idCard,

        @NotBlank(message = "Quan hệ với chủ hộ không được để trống")
        @Size(max = 30, message = "Quan hệ với chủ hộ tối đa 30 ký tự")
        String relation,

        ResidentStatus status,

        LocalDate tempStartDate,

        LocalDate tempEndDate,

        @Size(max = 255, message = "Ghi chú tạm trú/tạm vắng tối đa 255 ký tự")
        String tempNote
) {}
