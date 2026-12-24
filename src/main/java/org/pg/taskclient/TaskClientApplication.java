package org.pg.taskclient;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the TaskClient Spring Boot application.
 * <p>
 * Boots the To-Do AI chatbot web interface, REST endpoints, Ollama chat client,
 * and Streamable HTTP MCP client connection to {@code taskServer}.
 */
@SpringBootApplication
public class TaskClientApplication {

    /**
     * Launches the Spring Boot application.
     *
     * @param args command-line arguments passed to the application
     */
    public static void main(String[] args) {
        SpringApplication.run(TaskClientApplication.class, args);
    }

}
