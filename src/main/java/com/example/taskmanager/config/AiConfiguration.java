package com.example.taskmanager.config;

import java.time.Duration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfiguration {

	@Bean
	RestClient aiRestClient(AiProperties aiProperties) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(Duration.ofSeconds(aiProperties.getTimeoutSeconds()));
		requestFactory.setReadTimeout(Duration.ofSeconds(aiProperties.getTimeoutSeconds()));

		return RestClient.builder()
				.requestFactory(requestFactory)
				.build();
	}

}
