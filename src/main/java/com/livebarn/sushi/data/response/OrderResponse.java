package com.livebarn.sushi.data.response;


import com.livebarn.sushi.data.model.Order;
import com.livebarn.sushi.data.model.Response;

public class OrderResponse extends Response {
    private Order order;

    // Getter and Setter
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
}