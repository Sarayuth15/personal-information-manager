package com.pim.dashboard.service;

import com.pim.dashboard.dto.DashboardStatsResponse;
import com.pim.dashboard.dto.DashboardStatsResponse.DailyCount;
import com.pim.message.repository.TelegramMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTests {

	private static final long USER_ID = 7L;

	private static final ZoneId BANGKOK = ZoneId.of("Asia/Bangkok"); // UTC+7, no DST

	/**
	 * Wednesday 2026-01-21 18:00 UTC = Thursday 2026-01-22 01:00 in Bangkok,
	 * so "today" differs between UTC and the user's zone.
	 */
	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-01-21T18:00:00Z"), ZoneOffset.UTC);

	@Mock
	private TelegramMessageRepository repository;

	private DashboardService service;

	@BeforeEach
	void setUp() {
		service = new DashboardService(repository, CLOCK);
		lenient().when(repository.findTop5ByUserIdOrderByMessageDateDescIdDesc(USER_ID)).thenReturn(List.of());
		lenient().when(repository.findMessageDatesSince(anyLong(), any())).thenReturn(List.of());
	}

	@Test
	void usesDayWeekAndMonthBoundariesOfTheRequestedZone() {
		when(repository.countByUserId(USER_ID)).thenReturn(100L);
		// Thursday 2026-01-22 00:00 Bangkok
		when(repository.countByUserIdAndMessageDateGreaterThanEqual(USER_ID, Instant.parse("2026-01-21T17:00:00Z")))
				.thenReturn(2L);
		// Monday 2026-01-19 00:00 Bangkok
		when(repository.countByUserIdAndMessageDateGreaterThanEqual(USER_ID, Instant.parse("2026-01-18T17:00:00Z")))
				.thenReturn(5L);
		// 2026-01-01 00:00 Bangkok
		when(repository.countByUserIdAndMessageDateGreaterThanEqual(USER_ID, Instant.parse("2025-12-31T17:00:00Z")))
				.thenReturn(40L);

		DashboardStatsResponse stats = service.stats(USER_ID, BANGKOK);

		assertThat(stats.timeZone()).isEqualTo("Asia/Bangkok");
		assertThat(stats.totalMessages()).isEqualTo(100);
		assertThat(stats.todayMessages()).isEqualTo(2);
		assertThat(stats.weekMessages()).isEqualTo(5);
		assertThat(stats.monthMessages()).isEqualTo(40);
	}

	@Test
	void buildsThirtyDaysOfActivityInTheUsersZoneIncludingEmptyDays() {
		Instant firstDayStart = Instant.parse("2025-12-23T17:00:00Z"); // 2025-12-24 00:00 Bangkok
		when(repository.findMessageDatesSince(USER_ID, firstDayStart)).thenReturn(List.of(
				Instant.parse("2025-12-23T17:00:00Z"),   // 2025-12-24 00:00 Bangkok (first day)
				Instant.parse("2026-01-21T16:59:59Z"),   // 2026-01-21 23:59:59 Bangkok
				Instant.parse("2026-01-21T17:00:00Z"),   // 2026-01-22 00:00 Bangkok (today)
				Instant.parse("2026-01-21T17:30:00Z"))); // today

		List<DailyCount> activity = service.stats(USER_ID, BANGKOK).activity();

		assertThat(activity).hasSize(30);
		assertThat(activity.getFirst()).isEqualTo(new DailyCount(LocalDate.of(2025, 12, 24), 1));
		assertThat(activity.getLast()).isEqualTo(new DailyCount(LocalDate.of(2026, 1, 22), 2));
		assertThat(activity.get(28)).isEqualTo(new DailyCount(LocalDate.of(2026, 1, 21), 1));
		assertThat(activity.get(10).count()).isZero();
		assertThat(activity.stream().mapToLong(DailyCount::count).sum()).isEqualTo(4);
	}

	@Test
	void sameInstantIsADifferentDayInUtc() {
		DashboardStatsResponse stats = service.stats(USER_ID, ZoneId.of("UTC"));

		assertThat(stats.activity().getLast().date()).isEqualTo(LocalDate.of(2026, 1, 21));
	}

}
