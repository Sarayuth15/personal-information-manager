package com.pim.dashboard.controller;

import com.pim.dashboard.dto.DashboardStatsResponse;
import com.pim.dashboard.service.DashboardService;
import com.pim.support.WebSecurityTestConfig;
import com.pim.user.service.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DashboardController.class)
@ActiveProfiles("test")
@Import(WebSecurityTestConfig.class)
@WithMockUser
class DashboardControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private DashboardService dashboardService;

	@MockitoBean
	private CurrentUserProvider currentUserProvider;

	@BeforeEach
	void setUp() {
		when(currentUserProvider.currentUserId()).thenReturn(7L);
		when(dashboardService.stats(eq(7L), any())).thenAnswer(invocation -> new DashboardStatsResponse(
				invocation.getArgument(1, ZoneId.class).getId(), 12, 2, 5, 9, List.of(),
				List.of(new DashboardStatsResponse.DailyCount(LocalDate.of(2026, 1, 18), 3))));
	}

	@Test
	void returnsStatsForRequestedTimeZone() throws Exception {
		mockMvc.perform(get("/api/dashboard/stats").param("tz", "Asia/Bangkok"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.timeZone").value("Asia/Bangkok"))
				.andExpect(jsonPath("$.data.totalMessages").value(12))
				.andExpect(jsonPath("$.data.todayMessages").value(2))
				.andExpect(jsonPath("$.data.weekMessages").value(5))
				.andExpect(jsonPath("$.data.monthMessages").value(9))
				.andExpect(jsonPath("$.data.activity[0].date").value("2026-01-18"))
				.andExpect(jsonPath("$.data.activity[0].count").value(3));

		verify(dashboardService).stats(7L, ZoneId.of("Asia/Bangkok"));
	}

	@Test
	void defaultsToUtc() throws Exception {
		mockMvc.perform(get("/api/dashboard/stats")).andExpect(status().isOk());

		verify(dashboardService).stats(7L, ZoneId.of("UTC"));
	}

	@Test
	void rejectsUnknownTimeZone() throws Exception {
		mockMvc.perform(get("/api/dashboard/stats").param("tz", "Mars/Olympus"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));

		verifyNoInteractions(dashboardService);
	}

}
