package com.example.georesq;

import org.springframework.boot.SpringApplication;

public class TestGeoResQApplication {

	public static void main(String[] args) {
		SpringApplication.from(GeoResQApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
