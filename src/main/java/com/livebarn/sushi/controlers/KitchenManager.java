package com.livebarn.sushi.controlers;


import com.livebarn.sushi.data.dao.OrderDAO;
import com.livebarn.sushi.data.dao.OrderProgressDAO;
import com.livebarn.sushi.data.dao.SushiDAO;
import com.livebarn.sushi.data.model.Order;
import com.livebarn.sushi.data.model.OrderProgress;
import com.livebarn.sushi.data.model.Sushi;
import org.springframework.stereotype.Service;

import org.springframework.scheduling.annotation.Scheduled;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Service
public class KitchenManager {
    private final int MAX_CHEF = 3;
    private final SushiDAO sushiDAO;

    // Memory Queues & Trackers
    private final ConcurrentHashMap<Integer, OrderState> orderTracker = new ConcurrentHashMap<>();
    private final ConcurrentLinkedDeque<OrderState> pendingQueue = new ConcurrentLinkedDeque<>();
    private final ConcurrentLinkedDeque<OrderState> highPriorityQueue = new ConcurrentLinkedDeque<>();
    private final ConcurrentHashMap<Integer, OrderState> activeChefs = new ConcurrentHashMap<>();

    // Analytics Counters
    private long totalServerTicks = 0;
    private long busyChefTicks = 0;

    public long getTotalServerTicks() {
        return totalServerTicks;
    }

    public void setTotalServerTicks(long totalServerTicks) {
        this.totalServerTicks = totalServerTicks;
    }

    public long getBusyChefTicks() {
        return busyChefTicks;
    }

    public void setBusyChefTicks(long busyChefTicks) {
        this.busyChefTicks = busyChefTicks;
    }

    // Repositories for background database updates
    private final OrderDAO orderDAO;
    private final OrderProgressDAO orderProgressDAO;

    public KitchenManager(OrderDAO orderDAO, OrderProgressDAO orderProgressDAO, SushiDAO sushiDAO) {
        this.orderDAO = orderDAO;
        this.orderProgressDAO = orderProgressDAO;
        this.sushiDAO = sushiDAO;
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
        if (state != null && !state.getStatus().equals("finished")) {
            state.setStatus("cancelled");
            activeChefs.remove(id);
            pendingQueue.remove(state);
            highPriorityQueue.remove(state);
        }
    }

    public void pauseOrder(int id) {
        OrderState state = orderTracker.get(id);
        if (state != null && !state.getStatus().equals("finished")) {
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
        // 1. UTILIZATION TRACKING
        totalServerTicks++;
        busyChefTicks += activeChefs.size();

        // 2. COOKING
        for (OrderState order : activeChefs.values()) {
            order.setTimeSpent(order.getTimeSpent() + 1);

            // Update time_spent in DB
            OrderProgress progress = orderProgressDAO.findById(order.getOrderId()).orElse(null);
            if (progress != null) {
                if (order.getTimeSpent() >= order.getTimeToMake()) {
                    progress.setTimeSpent(order.getTimeToMake());
                } else {
                    progress.setTimeSpent(order.getTimeSpent());
                }
                orderProgressDAO.save(progress);
            }

            // Check if finished
            if (order.getTimeSpent() >= order.getTimeToMake()) {
                order.setStatus("finished");
                order.setTimeSpent(order.getTimeToMake());
                order.setFinishedAtMillis(System.currentTimeMillis()); // Analytics: Record finish time
                activeChefs.remove(order.getOrderId());

                // RESTORED: Update Order DB status to finished (statusId 4)
                Order dbOrder = orderDAO.findById(order.getOrderId()).orElse(null);
                if (dbOrder != null) {
                    dbOrder.setStatusId(4);
                    orderDAO.save(dbOrder);
                }
            }
        }

        // 3. ASSIGNING
        while (activeChefs.size() < MAX_CHEF) {
            OrderState nextOrder = null;

            if (!highPriorityQueue.isEmpty()) {
                nextOrder = highPriorityQueue.poll();
            } else if (!pendingQueue.isEmpty()) {
                nextOrder = pendingQueue.poll();
                nextOrder.setStatus("in-progress");

                // Analytics: Record start time
                if (nextOrder.getStartedAtMillis() == 0) {
                    nextOrder.setStartedAtMillis(System.currentTimeMillis());
                }

                // RESTORED: Update Order DB status to in-progress (statusId 2)
                Order dbOrder = orderDAO.findById(nextOrder.getOrderId()).orElse(null);
                if (dbOrder != null) {
                    dbOrder.setStatusId(2);
                    orderDAO.save(dbOrder);
                }
            }

            if (nextOrder != null) {
                activeChefs.put(nextOrder.getOrderId(), nextOrder);
            } else {
                break;
            }
        }
    }

    public Map<String, Object> getAnalytics() {
        double totalWaitSeconds = 0;
        int startedOrderCount = 0;

        double totalMakeSeconds = 0;
        int finishedOrderCount = 0;

        Map<String, Integer> sushiCounts = new HashMap<>();
        Map<String, Integer> ordersByHour = new HashMap<>();

        for (OrderState order : orderTracker.values()) {
            // 1. Most Popular Sushi
            sushiCounts.put(order.getSushiName(), sushiCounts.getOrDefault(order.getSushiName(), 0) + 1);

            // 2. Orders By Hour
            ZonedDateTime zdt = Instant.ofEpochMilli(order.getCreatedAtMillis()).atZone(ZoneId.systemDefault());
            String hourKey = String.valueOf(zdt.getHour());
            ordersByHour.put(hourKey, ordersByHour.getOrDefault(hourKey, 0) + 1);

            // 3. Average Wait Time (Created to In-Progress)
            if (order.getStartedAtMillis() > 0) {
                totalWaitSeconds += (order.getStartedAtMillis() - order.getCreatedAtMillis()) / 1000.0;
                startedOrderCount++;
            }

            // 4. Average Make Time (In-Progress to Finished)
            if (order.getFinishedAtMillis() > 0) {
                totalMakeSeconds += (order.getFinishedAtMillis() - order.getStartedAtMillis()) / 1000.0;
                finishedOrderCount++;
            }
        }

        double avgWait = startedOrderCount > 0 ? totalWaitSeconds / startedOrderCount : 0.0;
        double avgMake = finishedOrderCount > 0 ? totalMakeSeconds / finishedOrderCount : 0.0;

        // Max capacity is total ticks * # of chefs
        double utilization = totalServerTicks > 0 ? (double) busyChefTicks / (totalServerTicks * (float) MAX_CHEF) : 0.0;

        // Find most popular sushi string
        Map<Integer, Integer> dbSushiCounts = new HashMap<>();
        Iterable<Order> allOrders = orderDAO.findAll();

        for (Order dbOrder : allOrders) {
            int sId = dbOrder.getSushiId();
            dbSushiCounts.put(sId, dbSushiCounts.getOrDefault(sId, 0) + 1);
        }

        int topSushiId = -1;
        int maxDBCount = -1;
        for (Map.Entry<Integer, Integer> entry : dbSushiCounts.entrySet()) {
            if (entry.getValue() > maxDBCount) {
                maxDBCount = entry.getValue();
                topSushiId = entry.getKey();
            }
        }

        String mostPopular = "";
        if (topSushiId != -1) {
            // Depending on your DAO, this might be findById or getById
            Sushi popularSushi = sushiDAO.findById(topSushiId).orElse(null);
            if (popularSushi != null) {
                mostPopular = popularSushi.getName();
            }
        }

        // Build Response Map
        Map<String, Object> response = new HashMap<>();
        // Rounding to 1 decimal place to match the example output
        response.put("averageWaitTime", Math.round(avgWait * 10.0) / 10.0);
        response.put("averageMakeTime", Math.round(avgMake * 10.0) / 10.0);
        response.put("chefUtilization", Math.round(utilization * 100.0) / 100.0);
        response.put("mostPopularSushi", mostPopular);
        response.put("ordersByHour", ordersByHour);
        response.put("code", 0);
        response.put("msg", "Analytics retrieved");

        return response;
    }
}