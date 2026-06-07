package com.livebarn.sushi.data.response;

public class OrderStatusItem {
    private int orderId;
    private long timeSpent;

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public long getTimeSpent() { return timeSpent; }
    public void setTimeSpent(long timeSpent) { this.timeSpent = timeSpent; }
}
