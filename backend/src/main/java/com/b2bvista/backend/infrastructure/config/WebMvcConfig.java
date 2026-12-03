package com.b2bvista.backend.infrastructure.config;

import com.b2bvista.backend.infrastructure.security.TenantInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Instantiate directly to prevent NoSuchBeanDefinitionException in test slices
        registry.addInterceptor(new TenantInterceptor()).addPathPatterns("/api/**");
    }
}
