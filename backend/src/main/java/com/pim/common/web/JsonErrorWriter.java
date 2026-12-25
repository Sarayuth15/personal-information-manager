package com.pim.common.web;

import com.pim.common.exception.ErrorCode;
import com.pim.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Writes an {@link ApiResponse} failure directly to the servlet response, for
 * errors raised in filters (security, webhook secret) before a controller and
 * {@link com.pim.common.exception.GlobalExceptionHandler} are involved.
 */
@Component
public class JsonErrorWriter {

	private final ObjectMapper objectMapper;

	public JsonErrorWriter(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public void write(HttpServletResponse response, ErrorCode code, String message) throws IOException {
		response.setStatus(code.getStatus().value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		objectMapper.writeValue(response.getOutputStream(), ApiResponse.failure(code, message));
	}

}
