package com.orderservice;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // ============================
    // GET ALL ORDERS
    // ============================
    @GetMapping
    public List<Order> getAllOrders() {
        return orderService.getAllOrders();
    }

    // ============================
    // CREATE ORDER WITH JWT
    // ============================
    @PostMapping
    public ResponseEntity<?> createOrder(
            @RequestBody Order order,
            HttpServletRequest request) {
        
        try {
            // Extract Authorization header
            String authHeader = request.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(401)
                        .body("Missing or invalid Authorization header");
            }

            // Real token (without "Bearer ")
            String jwtToken = authHeader.substring(7);

            // Pass full "Bearer token" to service
            String fullToken = "Bearer " + jwtToken;

            Order createdOrder = orderService.createOrder(order, fullToken);

            return ResponseEntity.ok(createdOrder);

        } catch (OrderValidationException e) {
            return ResponseEntity.badRequest().body(e.getMessage());

        } catch (Exception e) {
            return ResponseEntity.status(500)
                    .body("Internal Server Error: " + e.getMessage());
        }
    }

    // ============================
    // GET ORDERS BY USER ID
    // ============================
    @GetMapping("/user/{userId}")
    public List<Order> getOrdersByUser(@PathVariable Long userId) {
        return orderService.getOrdersByUserId(userId);
    }
}
