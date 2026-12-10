package com.bluemoon.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

/** Dữ liệu xóa mềm: đánh dấu người xóa và thời điểm xóa, dòng vẫn nằm trong DB nên khôi phục được. */
@MappedSuperclass
@Getter
public abstract class SoftDeletable {

    /** null = đang dùng. Mọi truy vấn nghiệp vụ phải lọc deletedAt IS NULL. */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "deleted_by")
    private User deletedBy;

    /** 0 khi đang dùng, bằng id khi đã xóa: nhờ vậy dùng lại được biển số / tên đợt thu đã xóa. */
    @Column(name = "deleted_key", nullable = false)
    private Long deletedKey = 0L;

    public abstract Long getId();

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public void markDeleted(User by, LocalDateTime at) {
        deletedAt = at;
        deletedBy = by;
        deletedKey = getId();
    }

    public void markRestored() {
        deletedAt = null;
        deletedBy = null;
        deletedKey = 0L;
    }

    public String getDeletedByName() {
        if (deletedBy == null) {
            return null;
        }
        return deletedBy.getFullName() == null ? deletedBy.getUsername() : deletedBy.getFullName();
    }
}
