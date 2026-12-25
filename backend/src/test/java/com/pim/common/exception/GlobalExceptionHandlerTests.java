package com.pim.common.exception;

import com.pim.support.WebSecurityTestConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ExceptionTestController.class)
@ActiveProfiles("test")
@Import(WebSecurityTestConfig.class)
@WithMockUser
class GlobalExceptionHandlerTests {

	private static final String BASE = "/test/errors";

	@Autowired
	private MockMvc mockMvc;

	@Test
	void wrapsSuccessfulResponses() throws Exception {
		mockMvc.perform(get(BASE + "/ok"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.status").value("fine"))
				.andExpect(jsonPath("$.timestamp").isString())
				.andExpect(jsonPath("$.error").doesNotExist());
	}

	@Test
	void returns404ForMissingResource() throws Exception {
		mockMvc.perform(get(BASE + "/not-found"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"))
				.andExpect(jsonPath("$.error.message").value("Message not found"))
				.andExpect(jsonPath("$.error.details").doesNotExist())
				.andExpect(jsonPath("$.data").doesNotExist());
	}

	@Test
	void usesStatusFromErrorCode() throws Exception {
		mockMvc.perform(get(BASE + "/conflict"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error.code").value("CONFLICT"));
	}

	@Test
	void reportsInvalidBodyFieldsWithoutEchoingValues() throws Exception {
		mockMvc.perform(post(BASE + "/body").with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"  \",\"code\":\"TOO-LONG-VALUE\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.error.details.length()").value(2))
				.andExpect(jsonPath("$.error.details[0].field").value("code"))
				.andExpect(jsonPath("$.error.details[1].field").value("name"))
				.andExpect(content().string(not(containsString("TOO-LONG-VALUE"))));
	}

	@Test
	void reportsInvalidRequestParameter() throws Exception {
		mockMvc.perform(get(BASE + "/params").param("size", "500"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.error.details[0].field").value("size"));
	}

	@Test
	void reportsMissingRequestParameter() throws Exception {
		mockMvc.perform(get(BASE + "/params"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.error.details[0].field").value("size"))
				.andExpect(jsonPath("$.error.details[0].message").value("is required"));
	}

	@Test
	void reportsWrongParameterType() throws Exception {
		mockMvc.perform(get(BASE + "/typed/not-a-number"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.details[0].field").value("id"))
				.andExpect(content().string(not(containsString("not-a-number"))));
	}

	@Test
	void rejectsMalformedJson() throws Exception {
		mockMvc.perform(post(BASE + "/body").with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\": "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.code").value("MALFORMED_REQUEST"))
				.andExpect(jsonPath("$.error.message").value("Request body is missing or malformed"));
	}

	@Test
	void rejectsUnsupportedContentType() throws Exception {
		mockMvc.perform(post(BASE + "/body").with(csrf())
						.contentType(MediaType.TEXT_PLAIN)
						.content("name=x"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.error.code").value("UNSUPPORTED_MEDIA_TYPE"));
	}

	@Test
	void rejectsUnsupportedMethod() throws Exception {
		mockMvc.perform(delete(BASE + "/ok").with(csrf()))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.error.code").value("METHOD_NOT_ALLOWED"));
	}

	@Test
	void returns404ForUnknownPath() throws Exception {
		mockMvc.perform(get("/no/such/path"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
	}

	@Test
	void hidesDetailsOfUnexpectedErrors() throws Exception {
		mockMvc.perform(get(BASE + "/boom"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.error.code").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.error.message").value("An unexpected error occurred"))
				.andExpect(content().string(not(containsString("secret"))))
				.andExpect(content().string(not(containsString("IllegalStateException"))));
	}

}
