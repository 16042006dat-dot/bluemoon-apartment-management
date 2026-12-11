package com.bluemoon.backend.repository;

import com.bluemoon.backend.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    @Query("SELECT f FROM Feedback f JOIN FETCH f.apartment WHERE f.apartment.id = :apartmentId ORDER BY f.createdAt DESC")
    List<Feedback> findByApartmentIdOrderByCreatedAtDesc(@Param("apartmentId") Long apartmentId);

    @Query("SELECT f FROM Feedback f JOIN FETCH f.apartment WHERE (:status IS NULL OR f.status = :status) ORDER BY f.createdAt DESC")
    List<Feedback> findAllWithApartment(@Param("status") String status);

    long countByStatus(String status);
}
