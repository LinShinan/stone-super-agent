package com.stone.ssagent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class StoneSuperAgentApplication {

	public static void main(String[] args) {
		SpringApplication.run(StoneSuperAgentApplication.class, args);
	}

}
