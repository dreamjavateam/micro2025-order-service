package com.orderservice;

import java.util.List;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

@Service
public class OrderService {

	private final OrderRepository orderRepository;
	private final RestTemplate lbRestTemplate; // Eureka Load Balancer
	private final RestTemplate normalRestTemplate; // API-Gateway direct call

	private static final String USER_SERVICE = "userService";

	public OrderService(OrderRepository orderRepository, @Qualifier("lbRestTemplate") RestTemplate lbRestTemplate,
			@Qualifier("normalRestTemplate") RestTemplate normalRestTemplate) {

		this.orderRepository = orderRepository;
		this.lbRestTemplate = lbRestTemplate;
		this.normalRestTemplate = normalRestTemplate;
	}

	@CircuitBreaker(name = USER_SERVICE, fallbackMethod = "userValidationFallback")
	public Order createOrder(Order order, String jwtToken) {

		if (order.getUserId() == null) {
			throw new OrderValidationException("userId is required");
		}

		// ============================
		// SWITCH: API-Gateway or Eureka
		// ============================
		boolean useGateway = false; // change to false to call via Eureka only

		String url;
		if (useGateway) {
			// API-Gateway (Spring Cloud Gateway)
			url = "http://localhost:8083/USER-SERVICE/api/users/" + order.getUserId();
		} else {
			// Eureka direct service name (load-balanced)
			url = "http://USER-SERVICE/api/users/" + order.getUserId();
		}

		// ============================
		// ADD JWT TOKEN IN HEADER
		// ============================
		HttpHeaders headers = new HttpHeaders();
		headers.set("Authorization", jwtToken); // already contains "Bearer <token>"

		HttpEntity<?> entity = new HttpEntity<>(headers);
		ResponseEntity<Object> response;
		


		// ============================
		// CALL USER SERVICE
		// ============================
		if (useGateway) {
			response = normalRestTemplate.exchange(url, HttpMethod.GET, entity, Object.class);
		} else {
			//response = lbRestTemplate.exchange(url, HttpMethod.GET, entity, Object.class);
			ResponseEntity<String> response2 =
					lbRestTemplate.getForEntity(url, String.class);
		}

		// User verified -> save order
		return orderRepository.save(order);
	}

	// ============================
	// CIRCUIT BREAKER FALLBACK
	// ============================
	public Order userValidationFallback(Order order, Throwable t) {
		throw new OrderValidationException("User-Service is down. Try again later.");
	}

	public List<Order> getOrdersByUserId(Long userId) {
		return orderRepository.findByUserId(userId);
	}

	public List<Order> getAllOrders() {
		return orderRepository.findAll();
	}
}
