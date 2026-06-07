package com.livebarn.sushi.controlers;

import com.livebarn.sushi.data.dao.OrderDAO;
import com.livebarn.sushi.data.dao.OrderProgressDAO;
import com.livebarn.sushi.data.dao.StatusDAO;
import com.livebarn.sushi.data.dao.SushiDAO;
import com.livebarn.sushi.data.model.*;
import com.livebarn.sushi.data.requests.OrderRequest;
import com.livebarn.sushi.data.response.OrderResponse;
import com.livebarn.sushi.data.response.OrderStatusItem;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderDAO orderDAO;
    private final SushiDAO sushiDAO;
    private final StatusDAO statusDAO;
    private final OrderProgressDAO orderProgressDAO;
    private final KitchenManager kitchenManager;

    // Dependency injection via constructor
    public OrderController(OrderDAO orderDAO, SushiDAO sushiDAO, StatusDAO statusDAO, OrderProgressDAO orderProgressDAO, KitchenManager kitchenManager) {
        this.orderDAO = orderDAO;
        this.sushiDAO = sushiDAO;
        this.statusDAO = statusDAO;
        this.orderProgressDAO = orderProgressDAO;
        this.kitchenManager = kitchenManager;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@RequestBody OrderRequest request) {
        Order newOrder = new Order();
        newOrder.setStatusId(1); // created

        // 1. Map the sushi_name to a sushiId
        Sushi sushi = sushiDAO.findByName(request.getSushi_name());
        int sushiId = (sushi != null && sushi.getId() != null) ? sushi.getId() : -1;
        
        if (sushiId == -1) {
            OrderResponse response = new OrderResponse();
            response.setCode(1);
            response.setMsg("Order does not exist");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        int timeToMake = (sushi != null) ? sushi.getTimeToMake() : 0;
        newOrder.setSushiId(sushiId);

        // 2. Save to database
        Order savedOrder = orderDAO.save(newOrder);

        // 3. Initialize the time tracking table to 0 seconds
        OrderProgress progress = new OrderProgress(savedOrder.getId(), 0);
        orderProgressDAO.save(progress);

        // 4. Pass it to the Tick System (Memory)
        // This is instant and won't block the REST response
        kitchenManager.submitOrder(savedOrder.getId(), timeToMake);

        // 5. Build exact response format
        OrderResponse response = new OrderResponse();
        response.setCode(0);
        response.setMsg("Order created");
        response.setOrder(savedOrder);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    @DeleteMapping("/{order_id}")
    public ResponseEntity<Response> cancelOrder(@PathVariable("order_id") Integer id) {
        Order order = orderDAO.findById(id).orElse(null);
        if (order == null) {
            Response response = new Response();
            response.setCode(1);
            response.setMsg("Order not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        if (order.getStatusId() == 5) {
            Response response = new Response();
            response.setCode(1);
            response.setMsg("Order already cancelled");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        if (order.getStatusId() == 4) {
            Response response = new Response();
            response.setCode(1);
            response.setMsg("Order finished");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        order.setStatusId(5);
        orderDAO.save(order);
        kitchenManager.cancelOrder(id);

        Response response = new Response();
        response.setCode(0);
        response.setMsg("Order cancelled");
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{order_id}/pause")
    public ResponseEntity<Response> pauseOrder(@PathVariable("order_id") Integer id) {
        Response response = new Response();
        Order order = orderDAO.findById(id).orElse(null);
        if (order == null) {
            response.setCode(1);
            response.setMsg("Order not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        if (order.getStatusId() == 5) {
            response.setCode(1);
            response.setMsg("Order cancelled");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        if (order.getStatusId() == 4) {
            response.setCode(1);
            response.setMsg("Order finished");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        order.setStatusId(3);
        orderDAO.save(order);
        kitchenManager.pauseOrder(id);

        response.setCode(0);
        response.setMsg("Order paused");
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{order_id}/resume")
    public ResponseEntity<Response> resumeOrder(@PathVariable("order_id") Integer id) {
        Response response = new Response();

        Order order = orderDAO.findById(id).orElse(null);
        if (order == null) {
            response.setCode(1);
            response.setMsg("Order not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        if (order.getStatusId() != 3) {
            response.setCode(1);
            response.setMsg("Order not paused: invalid state");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        order.setStatusId(2);
        orderDAO.save(order);
        kitchenManager.resumeOrder(id);

        response.setCode(0);
        response.setMsg("Order resumed");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, List<OrderStatusItem>>> getOrderStatus() {
        List<Status> statuses = statusDAO.findAll();
        List<Order> orders = orderDAO.findAll();

        Map<Integer, String> statusMap = new HashMap<>();
        Map<String, List<OrderStatusItem>> result = new HashMap<>();

        // Map statuses and create empty lists in the result
        for (Status status : statuses) {
            statusMap.put(status.getId(), status.getName());
            String key = status.getName().equals("finished") ? "completed" : status.getName();
            result.put(key, new ArrayList<>());
        }

        // Group the orders
        for (Order order : orders) {
            String dbStatusName = statusMap.getOrDefault(order.getStatusId(), "unknown");
            String key = dbStatusName.equals("finished") ? "completed" : dbStatusName;

            OrderStatusItem item = new OrderStatusItem();
            item.setOrderId(order.getId());
            item.setTimeSpent(kitchenManager.getTimeSpent(order.getId())); // Hardcoded to zero for now

            if (result.containsKey(key)) {
                result.get(key).add(item);
            }
        }

        return ResponseEntity.ok(result);
    }


    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> getAnalytics() {
        return ResponseEntity.ok(kitchenManager.getAnalytics());
    }
}