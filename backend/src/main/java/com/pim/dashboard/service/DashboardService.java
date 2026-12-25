package com.pim.dashboard.service;

import com.pim.dashboard.dto.DashboardStatsResponse;
import com.pim.dashboard.dto.DashboardStatsResponse.DailyCount;
import com.pim.message.dto.MessageSummaryResponse;
import com.pim.message.repository.TelegramMessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Message statistics for a user's dashboard.
 *
 * <p>Timestamps are stored in UTC, but "today", "this week" and "this month"
 * depend on where the user is, so boundaries are computed in the requested
 * time zone. Daily activity is bucketed in Java rather than with MySQL's
 * {@code CONVERT_TZ}, which needs time-zone tables that are often not loaded.
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

	static final int ACTIVITY_DAYS = 30;

	private final TelegramMessageRepository messageRepository;

	private final Clock clock;

	public DashboardService(TelegramMessageRepository messageRepository, Clock clock) {
		this.messageRepository = messageRepository;
		this.clock = clock;
	}

	public DashboardStatsResponse stats(Long userId, ZoneId zone) {
		LocalDate today = LocalDate.now(clock.withZone(zone));
		Instant startOfToday = today.atStartOfDay(zone).toInstant();
		Instant startOfWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay(zone)
				.toInstant();
		Instant startOfMonth = today.withDayOfMonth(1).atStartOfDay(zone).toInstant();

		List<MessageSummaryResponse> recent = messageRepository.findTop5ByUserIdOrderByMessageDateDescIdDesc(userId)
				.stream()
				.map(MessageSummaryResponse::from)
				.toList();

		return new DashboardStatsResponse(
				zone.getId(),
				messageRepository.countByUserId(userId),
				messageRepository.countByUserIdAndMessageDateGreaterThanEqual(userId, startOfToday),
				messageRepository.countByUserIdAndMessageDateGreaterThanEqual(userId, startOfWeek),
				messageRepository.countByUserIdAndMessageDateGreaterThanEqual(userId, startOfMonth),
				recent,
				dailyActivity(userId, today, zone));
	}

	private List<DailyCount> dailyActivity(Long userId, LocalDate today, ZoneId zone) {
		LocalDate firstDay = today.minusDays(ACTIVITY_DAYS - 1L);
		Map<LocalDate, Long> countsByDay = messageRepository
				.findMessageDatesSince(userId, firstDay.atStartOfDay(zone).toInstant())
				.stream()
				.collect(Collectors.groupingBy(instant -> LocalDate.ofInstant(instant, zone), Collectors.counting()));

		List<DailyCount> activity = new ArrayList<>(ACTIVITY_DAYS);
		for (LocalDate day = firstDay; !day.isAfter(today); day = day.plusDays(1)) {
			activity.add(new DailyCount(day, countsByDay.getOrDefault(day, 0L)));
		}
		return activity;
	}

}
