package com.pim.dashboard.controller;

import com.pim.common.exception.ApiException;
import com.pim.common.exception.ErrorCode;
import com.pim.common.response.ApiResponse;
import com.pim.dashboard.dto.DashboardStatsResponse;
import com.pim.dashboard.service.DashboardService;
import com.pim.user.service.CurrentUserProvider;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.DateTimeException;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

	private final DashboardService dashboardService;

	private final CurrentUserProvider currentUserProvider;

	public DashboardController(DashboardService dashboardService, CurrentUserProvider currentUserProvider) {
		this.dashboardService = dashboardService;
		this.currentUserProvider = currentUserProvider;
	}

	/**
	 * @param tz IANA time zone used for today/week/month boundaries, e.g.
	 *           {@code Asia/Bangkok}. Defaults to UTC.
	 */
	@GetMapping("/stats")
	public ApiResponse<DashboardStatsResponse> stats(
			@RequestParam(defaultValue = "UTC") @Size(max = 64) String tz) {
		return ApiResponse.success(dashboardService.stats(currentUserProvider.currentUserId(), parseZone(tz)));
	}

	private static ZoneId parseZone(String tz) {
		try {
			return ZoneId.of(tz.trim());
		}
		catch (DateTimeException ex) {
			throw new ApiException(ErrorCode.VALIDATION_FAILED, "tz must be a valid IANA time zone, e.g. Asia/Bangkok");
		}
	}

}
