package com.pim.message.repository;

import com.pim.message.entity.TelegramMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TelegramMessageRepository
		extends JpaRepository<TelegramMessage, Long>, JpaSpecificationExecutor<TelegramMessage> {

	boolean existsByTelegramUpdateId(Long telegramUpdateId);

	/** Finds a message only if it belongs to the given user. */
	Optional<TelegramMessage> findByIdAndUserId(Long id, Long userId);

	long countByUserId(Long userId);

	long countByUserIdAndMessageDateGreaterThanEqual(Long userId, Instant from);

	List<TelegramMessage> findTop5ByUserIdOrderByMessageDateDescIdDesc(Long userId);

	/** Message timestamps since {@code from}, used to build per-day activity counts. */
	@Query("select m.messageDate from TelegramMessage m where m.user.id = :userId and m.messageDate >= :from")
	List<Instant> findMessageDatesSince(@Param("userId") Long userId, @Param("from") Instant from);

}
