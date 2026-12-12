package com.ceng413.backend.config;

import java.io.IOException;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Serves the React single-page app and forwards unknown paths to its
 * index.html, so a deep link such as /projects/3/sprints survives a browser
 * refresh instead of returning 404.
 *
 * <p>API, health and actuator paths are excluded: there, a miss must stay a
 * real 404 rather than quietly returning an HTML page with status 200, which
 * would make a mistyped endpoint look like a working one.
 *
 * <p>In local development there is no bundle on the classpath, so this
 * resolves to nothing and Spring's usual 404 applies. The bundle is only
 * present in the container image, where the Dockerfile copies the Vite build
 * into static resources.
 */
@Configuration
public class SpaForwardingConfig implements WebMvcConfigurer {

    private static final String[] BACKEND_PREFIXES = {"api/", "actuator/"};
    private static final String[] BACKEND_EXACT = {"healthz", "readyz"};

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {

                    @Override
                    protected Resource getResource(String resourcePath, Resource location)
                            throws IOException {
                        Resource requested = location.createRelative(resourcePath);
                        if (requested.exists() && requested.isReadable()) {
                            return requested;
                        }
                        if (isBackendPath(resourcePath)) {
                            return null;
                        }
                        Resource index = new ClassPathResource("static/index.html");
                        return index.exists() ? index : null;
                    }
                });
    }

    private boolean isBackendPath(String resourcePath) {
        for (String prefix : BACKEND_PREFIXES) {
            if (resourcePath.startsWith(prefix)) {
                return true;
            }
        }
        for (String exact : BACKEND_EXACT) {
            if (resourcePath.equals(exact)) {
                return true;
            }
        }
        return false;
    }
}
