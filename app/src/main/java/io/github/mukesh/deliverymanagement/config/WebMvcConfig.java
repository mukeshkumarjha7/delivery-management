package io.github.mukesh.deliverymanagement.config;

import io.github.mukesh.deliverymanagement.common.controller.AuthenticatedApiController;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix("/api",
                AuthenticatedApiController.class::isAssignableFrom);
    }
}
