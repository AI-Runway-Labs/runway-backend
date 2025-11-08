package com.example.runway_backend

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.HttpStatus
import kotlin.test.assertEquals

@SpringBootTest
class RunwayBackendApplicationTests {

	@Test
	fun contextLoads() {
	}

	@Test
	fun testHelloWorld() {
		val response = testRestTemplate.getForEntity("/api/hello", String::class.java)
		assertEquals(HttpStatus.OK, response.statusCode)
		assertEquals("Hello, World!", response.body)
	}

}
