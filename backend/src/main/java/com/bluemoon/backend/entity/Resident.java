package com.bluemoon.backend.entity;

import com.bluemoon.backend.enums.ResidentStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Cư dân / nhân khẩu của căn hộ (kể cả người không có tài khoản đăng nhập, vd trẻ em).
 * Chủ hộ là người có relation = "Chủ hộ".
 * Khác bảng users: users chỉ lưu người có tài khoản đăng nhập app.
 */
@Entity
@Table(name = "residents", indexes = @Index(name = "idx_residents_apartment", columnList = "apartment_id"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Resident {

    public static final String HEAD_OF_HOUSEHOLD = "Chủ hộ";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Xóa căn hộ thì xóa luôn nhân khẩu (ON DELETE CASCADE). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Apartment apartment;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    /** Giới tính: Nam / Nữ / Khác. */
    @Column(length = 10)
    private String gender;

    /** Ngày sinh. */
    @Column(name = "dob")
    private LocalDate dob;

    /** Số CCCD/CMND. */
    @Column(name = "id_card", length = 20)
    private String idCard;

    /** Quan hệ với chủ hộ: Chủ hộ, Vợ, Chồng, Con, Bố, Mẹ... */
    @Column(nullable = false, length = 30)
    private String relation;

    /** RESIDENT (Thường trú) / TEMP_AWAY (Tạm vắng) / TEMP_RESIDENT (Tạm trú). */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ResidentStatus status = ResidentStatus.RESIDENT;

    /** Ngày bắt đầu tạm trú / tạm vắng (US03). */
    @Column(name = "temp_start_date")
    private LocalDate tempStartDate;

    /** Ngày kết thúc tạm trú / tạm vắng (US03). */
    @Column(name = "temp_end_date")
    private LocalDate tempEndDate;

    /** Ghi chú / lý do / nơi đến tạm trú, tạm vắng. */
    @Column(name = "temp_note", length = 255)
    private String tempNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public boolean isHeadOfHousehold() {
        return HEAD_OF_HOUSEHOLD.equalsIgnoreCase(relation);
    }
}
