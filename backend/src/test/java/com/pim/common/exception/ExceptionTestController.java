package com.pim.common.exception;

import com.pim.common.response.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Test-only endpoints that trigger each error path of {@link GlobalExceptionHandler}. */
@RestController
@RequestMapping("/test/errors")
class ExceptionTestController {

	record SampleRequest(@NotBlank String name, @Size(max = 5) String code) {
	}

	@GetMapping("/ok")
	ApiResponse<Map<String, String>> ok() {
		return ApiResponse.success(Map.of("status", "fine"));
	}

	@GetMapping("/not-found")
	ApiResponse<Void> notFound() {
		throw new ResourceNotFoundException("Message");
	}

	@GetMapping("/conflict")
	ApiResponse<Void> conflict() {
		throw new ApiException(ErrorCode.CONFLICT, "Already exists");
	}

	@PostMapping("/body")
	ApiResponse<SampleRequest> body(@Valid @RequestBody SampleRequest request) {
		return ApiResponse.success(request);
	}

	@GetMapping("/params")
	ApiResponse<Integer> params(@RequestParam @Min(1) @Max(100) int size) {
		return ApiResponse.success(size);
	}

	@GetMapping("/typed/{id}")
	ApiResponse<Long> typed(@PathVariable Long id) {
		return ApiResponse.success(id);
	}

	@GetMapping("/boom")
	ApiResponse<Void> boom() {
		throw new IllegalStateException("internal secret detail");
	}

}
