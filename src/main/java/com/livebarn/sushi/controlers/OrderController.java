package com.livebarn.sushi.controlers;

import com.livebarn.sushi.data.dao.OrderDAO;
import com.livebarn.sushi.data.dao.SushiDAO;
import com.livebarn.sushi.data.model.Order;
import com.livebarn.sushi.data.model.Response;
import com.livebarn.sushi.data.model.Sushi;
import com.livebarn.sushi.data.requests.OrderRequest;
import com.livebarn.sushi.data.response.OrderResponse;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderDAO orderDAO;
    private final SushiDAO sushiDAO;

    // Dependency injection via constructor
    public OrderController(OrderDAO orderDAO, SushiDAO sushiDAO) {
        this.orderDAO = orderDAO;
        this.sushiDAO = sushiDAO;
    }

    @PostMapping
    public OrderResponse createOrder(@RequestBody OrderRequest request) {
        Order newOrder = new Order();
        newOrder.setStatusId(1); // Set default status to 1 ("Created")

        // 2. Map the sushi_name to a sushiId
        Sushi sushi = sushiDAO.findByName(request.getSushi_name());
        int sushiId = (sushi != null && sushi.getId() != null) ? sushi.getId() : 99;
        newOrder.setSushiId(sushiId);

        // 3. Save to database
        Order savedOrder = orderDAO.save(newOrder);

        // 4. Build exact response format
        OrderResponse response = new OrderResponse();
        response.setCode(0);
        response.setMsg("Order created");
        response.setOrder(savedOrder);

        return response;
    }

    @DeleteMapping("/{order_id}")
    public Response cancelOrder(@PathVariable("id") Integer id) {
        // 1. Find the order by ID
        Order order = orderDAO.findById(id).orElse(null);
        if (order == null) {
            Response response = new Response();
            response.setCode(1);
            response.setMsg("Order not found");
            return response;
        }

        // 2. Update the status to "Cancelled" (statusId = 3)
        order.setStatusId(3);
        orderDAO.save(order);

        // 3. Build response
        Response response = new Response();
        response.setCode(0);
        response.setMsg("Order cancelled");
        return response;
    }

    @PutMapping("/{order_id}/pause")
    public Response pauseOrder(@PathVariable("order_id") Integer id) {
        Response response = new Response();
        // 1. Find the order (or return an error if not found)
        Order order = orderDAO.findById(id).orElse(null);
        if (order == null) {
            response.setCode(1);
            response.setMsg("Order not found");
            return response;
        }

        // 2. Update status to 2 (Paused) and save
        order.setStatusId(2);
        Order savedOrder = orderDAO.save(order);

        // 3. Return success
        response.setCode(0);
        response.setMsg("Order paused");
        return response;
    }

    @PutMapping("/{order_id}/resume")
    public Response resumeOrder(@PathVariable("order_id") Integer id) {
        Response response = new Response();

        Order order = orderDAO.findById(id).orElse(null);
        if (order == null) {
            response.setCode(1);
            response.setMsg("Order not found");
            return response;
        }

        // Update status to 3 (Resumed) and save
        order.setStatusId(3);
        Order savedOrder = orderDAO.save(order);

        response.setCode(0);
        response.setMsg("Order resumed");
        return response;
    }
}
