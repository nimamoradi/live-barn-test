package com.livebarn.sushi.data.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "order_progress")
public class OrderProgress {
    public OrderProgress() {
    }

    public OrderProgress(Integer orderId, Integer timeSpent) {
        this.orderId = orderId;
        this.timeSpent = timeSpent;
    }

    @Id
    @Column(name = "order_id")
    private Integer orderId;

    @Column(name = "time_spent")
    private Integer timeSpent;

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public Integer getTimeSpent() {
        return timeSpent;
    }

    public void setTimeSpent(Integer timeSpent) {
        this.timeSpent = timeSpent;
    }
}
