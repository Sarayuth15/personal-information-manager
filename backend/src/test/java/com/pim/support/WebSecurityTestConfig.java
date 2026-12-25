package com.pim.support;

import com.pim.auth.config.SecurityConfig;
import com.pim.common.web.JsonErrorWriter;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

/**
 * Loads the real security rules into {@code @WebMvcTest} slices, which do not
 * pick up {@code @Configuration} classes on their own.
 */
@TestConfiguration(proxyBeanMethods = false)
@Import({ SecurityConfig.class, JsonErrorWriter.class })
public class WebSecurityTestConfig {
}
