package com.livebarn.sushi.controlers;


import com.livebarn.sushi.data.dao.OrderDAO;
import com.livebarn.sushi.data.dao.OrderProgressDAO;
import com.livebarn.sushi.data.model.Order;
import com.livebarn.sushi.data.model.OrderProgress;
import org.springframework.stereotype.Service;

import org.springframework.scheduling.annotation.Scheduled;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Service
public class KitchenManager {

    // Memory Queues & Trackers
    private final ConcurrentHashMap<Integer, OrderState> orderTracker = new ConcurrentHashMap<>();
    private final ConcurrentLinkedDeque<OrderState> pendingQueue = new ConcurrentLinkedDeque<>();
    private final ConcurrentLinkedDeque<OrderState> highPriorityQueue = new ConcurrentLinkedDeque<>();
    private final ConcurrentHashMap<Integer, OrderState> activeChefs = new ConcurrentHashMap<>();

    // Repositories for background database updates
    private final OrderDAO orderDAO;
    private final OrderProgressDAO orderProgressDAO;

    public KitchenManager(OrderDAO orderDAO, OrderProgressDAO orderProgressDAO) {
        this.orderDAO = orderDAO;
        this.orderProgressDAO = orderProgressDAO;
    }

    public void submitOrder(int orderId, int timeToMake) {
        OrderState state = new OrderState();
        state.setOrderId(orderId);
        state.setTimeToMake(timeToMake);
        state.setTimeSpent(0);
        state.setStatus("created");

        orderTracker.put(orderId, state);
        pendingQueue.addLast(state);
    }

    public void cancelOrder(int id) {
        OrderState state = orderTracker.get(id);
        if (state != null) {
            state.setStatus("cancelled");
            activeChefs.remove(id);
            pendingQueue.remove(state);
            highPriorityQueue.remove(state);
        }
    }

    public void pauseOrder(int id) {
        OrderState state = orderTracker.get(id);
        if (state != null) {
            state.setStatus("paused");
            activeChefs.remove(id); // Frees up the chef!
            pendingQueue.remove(state);
            highPriorityQueue.remove(state);
        }
    }

    public void resumeOrder(int id) {
        OrderState state = orderTracker.get(id);
        if (state != null) {
            state.setStatus("in-progress");
            // Add to the front of the line (High Priority)
            highPriorityQueue.addLast(state);
            // We do NOT add to activeChefs directly. The tick will grab it.
        }
    }

    public int getTimeSpent(int id) {
        OrderState state = orderTracker.get(id);
        return state != null ? state.getTimeSpent() : 0;
    }

    /**
     * The heart of the simulation. Runs exactly once per second.
     */
    @Scheduled(fixedRate = 1000)
    public synchronized void tick() {
        // 1. COOKING: Increment time for orders actively with a chef
        for (OrderState order : activeChefs.values()) {
            order.setTimeSpent(order.getTimeSpent() + 1);

            // Update time_spent in DB
            OrderProgress progress = orderProgressDAO.findById(order.getOrderId()).orElse(null);
            if (progress != null) {
                progress.setTimeSpent(order.getTimeSpent());
                orderProgressDAO.save(progress);
            }

            // Check if finished
            if (order.getTimeSpent() >= order.getTimeToMake()) {
                order.setStatus("finished");
                activeChefs.remove(order.getOrderId());

                // Update Order DB status to finished (Assuming statusId 4 = finished)
                Order dbOrder = orderDAO.findById(order.getOrderId()).orElse(null);
                if (dbOrder != null) {
                    dbOrder.setStatusId(4);
                    orderDAO.save(dbOrder);
                }
            }
        }

        // 2. ASSIGNING: Fill empty chefs (Max 3)
        while (activeChefs.size() < 3) {
            OrderState nextOrder = null;

            // Grab resumed orders first
            if (!highPriorityQueue.isEmpty()) {
                nextOrder = highPriorityQueue.poll();
            }
            // If no resumed orders, grab normal pending orders
            else if (!pendingQueue.isEmpty()) {
                nextOrder = pendingQueue.poll();
                nextOrder.setStatus("in-progress");

                // Update Order DB status to in-progress (Assuming statusId 2 = in-progress)
                Order dbOrder = orderDAO.findById(nextOrder.getOrderId()).orElse(null);
                if (dbOrder != null) {
                    dbOrder.setStatusId(2);
                    orderDAO.save(dbOrder);
                }
            }

            // Put the found order into the chef's hands
            if (nextOrder != null) {
                activeChefs.put(nextOrder.getOrderId(), nextOrder);
            } else {
                break; // No more orders waiting
            }
        }
    }
}