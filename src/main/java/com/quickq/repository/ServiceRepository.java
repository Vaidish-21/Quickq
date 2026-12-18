package com.quickq.repository;

import com.quickq.entity.ServiceItem;
import com.quickq.enums.ServiceStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ServiceRepository extends JpaRepository<ServiceItem, Long> {
    List<ServiceItem> findByStatusOrderByIdAsc(ServiceStatus status);
    List<ServiceItem> findAllByOrderByIdAsc();
    boolean existsByServiceCodeIgnoreCase(String code);
    boolean existsByServiceCodeIgnoreCaseAndIdNot(String code, Long id);

    /** Row lock: serialises token numbering and staff actions for one service. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ServiceItem s where s.id = :id")
    Optional<ServiceItem> findByIdForUpdate(@Param("id") Long id);
}
