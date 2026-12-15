package com.tutordeingles.backend.config;

import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ai.session.SessionRepository;

@Configuration
public class SessionConfig {

    @Bean
    public SessionRepository sessionRepository() {
        return InMemorySessionRepository.builder().build();
    }
}
