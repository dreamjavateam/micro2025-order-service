package com.orderservice;

public class OrderValidationException extends RuntimeException {
	public OrderValidationException(String message) {
		super(message);
	}
}
