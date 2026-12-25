package com.pim.dashboard.dto;

import com.pim.message.dto.MessageSummaryResponse;

import java.time.LocalDate;
import java.util.List;

/**
 * Dashboard statistics. Day, week and month boundaries are calculated in
 * {@code timeZone}; weeks start on Monday.
 *
 * @param activity message count per day for the last 30 days (oldest first,
 *                 days without messages included with a count of 0)
 */
public record DashboardStatsResponse(
		String timeZone,
		long totalMessages,
		long todayMessages,
		long weekMessages,
		long monthMessages,
		List<MessageSummaryResponse> recentMessages,
		List<DailyCount> activity) {

	public record DailyCount(LocalDate date, long count) {
	}

}
