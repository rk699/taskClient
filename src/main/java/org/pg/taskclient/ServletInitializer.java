package org.pg.taskclient;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * Servlet initializer for deploying {@link TaskClientApplication} as a WAR
 * in an external servlet container.
 */
public class ServletInitializer extends SpringBootServletInitializer {

    /**
     * Configures the application builder with {@link TaskClientApplication} as the primary source.
     *
     * @param application the {@link SpringApplicationBuilder} instance
     * @return the configured {@link SpringApplicationBuilder}
     */
    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(TaskClientApplication.class);
    }

}
