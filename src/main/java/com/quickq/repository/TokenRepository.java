package com.quickq.repository;

import com.quickq.entity.QueueToken;
import com.quickq.enums.TokenStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TokenRepository extends JpaRepository<QueueToken, Long>, JpaSpecificationExecutor<QueueToken> {

    @Query("select coalesce(max(t.sequenceNo), 0) from QueueToken t where t.service.id = :sid and t.bookingDate = :d")
    int maxSequence(@Param("sid") Long serviceId, @Param("d") LocalDate date);

    int countByServiceIdAndBookingDateAndStatus(Long serviceId, LocalDate date, TokenStatus status);

    int countByServiceIdAndBookingDateAndStatusAndSequenceNoLessThanEqual(Long serviceId, LocalDate date, TokenStatus status, int seq);

    List<QueueToken> findByServiceIdAndBookingDateAndStatusOrderBySequenceNoAsc(Long serviceId, LocalDate date, TokenStatus status);

    Optional<QueueToken> findFirstByServiceIdAndBookingDateAndStatusOrderBySequenceNoAsc(Long serviceId, LocalDate date, TokenStatus status);

    boolean existsByUserIdAndServiceIdAndBookingDateAndStatusIn(Long userId, Long serviceId, LocalDate date, Collection<TokenStatus> statuses);

    int countByUserIdAndBookingDate(Long userId, LocalDate date);

    int countByUserIdAndBookingDateAndStatusIn(Long userId, LocalDate date, Collection<TokenStatus> statuses);

    Optional<QueueToken> findFirstByUserIdAndBookingDateAndStatusInOrderByIdAsc(Long userId, LocalDate date, Collection<TokenStatus> statuses);

    List<QueueToken> findByUserIdOrderByIdDesc(Long userId);

    int countByBookingDate(LocalDate date);

    int countByBookingDateAndStatus(LocalDate date, TokenStatus status);

    boolean existsByServiceIdAndStatusIn(Long serviceId, Collection<TokenStatus> statuses);

    boolean existsByServiceId(Long serviceId);
}
