package com.foodretail.service;

import com.foodretail.dto.OrderDtos.*;
import com.foodretail.entity.*;
import com.foodretail.exception.ApiException;
import com.foodretail.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final FoodItemRepository foodItemRepository;
    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final OrderEventService orderEventService;

    public OrderService(OrderRepository orderRepository,
                        UserRepository userRepository,
                        FoodItemRepository foodItemRepository,
                        WalletRepository walletRepository,
                        WalletTransactionRepository transactionRepository,
                        OrderEventService orderEventService) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.foodItemRepository = foodItemRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.orderEventService = orderEventService;
    }

    @Transactional
    public OrderResponse placeOrder(Long customerId, PlaceOrderRequest req) {
        return createOrderInternal(customerId, req.items(), req.notes());
    }

    @Transactional
    public OrderResponse adminCreateOrder(AdminCreateOrderRequest req) {
        return createOrderInternal(req.customerId(), req.items(), req.notes());
    }

    private OrderResponse createOrderInternal(Long customerId, List<OrderItemInput> itemInputs, String notes) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Customer not found"));

        Wallet wallet = walletRepository.findByUserIdForUpdate(customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Customer wallet not found"));

        // Merge duplicate foodItemIds if any
        Map<Long, Integer> requestedQuantities = new LinkedHashMap<>();
        for (OrderItemInput input : itemInputs) {
            requestedQuantities.merge(input.foodItemId(), input.quantity(), Integer::sum);
        }

        Order order = new Order();
        order.setOrderNumber(generateOrderNumber());
        order.setCustomer(customer);
        order.setStatus(OrderStatus.PLACED);
        order.setNotes(notes);

        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (Map.Entry<Long, Integer> entry : requestedQuantities.entrySet()) {
            FoodItem foodItem = foodItemRepository.findByIdForUpdate(entry.getKey())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Food item not found: " + entry.getKey()));

            if (!foodItem.isActive()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, foodItem.getName() + " is currently unavailable");
            }
            int qty = entry.getValue();
            if (foodItem.getStockQuantity() < qty) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Insufficient stock for " + foodItem.getName() + " (available: " + foodItem.getStockQuantity() + ")");
            }

            foodItem.setStockQuantity(foodItem.getStockQuantity() - qty);
            foodItemRepository.save(foodItem);
            log.info("[Order] Reserved itemId={} ('{}') qty={} remainingStock={}",
                    foodItem.getId(), foodItem.getName(), qty, foodItem.getStockQuantity());

            OrderItem oi = new OrderItem(order, foodItem, foodItem.getName(), foodItem.getPrice(), qty);
            orderItems.add(oi);
            total = total.add(oi.getSubtotal());
        }

        if (wallet.getBalance().compareTo(total) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Insufficient wallet balance. Required: ₹" + total + ", Available: ₹" + wallet.getBalance());
        }

        wallet.setBalance(wallet.getBalance().subtract(total));
        walletRepository.save(wallet);

        order.setTotalAmount(total);
        order.setItems(orderItems);
        order = orderRepository.save(order);
        log.info("[Order] Placed orderNumber={} orderId={} customerId={} total={} remainingWalletBalance={}",
                order.getOrderNumber(), order.getId(), customerId, total, wallet.getBalance());

        transactionRepository.save(new WalletTransaction(
                wallet,
                TransactionType.DEBIT,
                TransactionReason.ORDER_PAYMENT,
                total,
                order.getId(),
                "Payment for order " + order.getOrderNumber()
        ));

        OrderResponse response = toResponse(order);
        orderEventService.broadcastOrderUpdate(response);
        return response;
    }

    public List<OrderResponse> getCustomerOrders(Long customerId) {
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<OrderResponse> getAllOrders(OrderStatus status, Long customerId) {
        List<Order> orders = (status != null)
                ? orderRepository.findByStatusOrderByCreatedAtDesc(status)
                : orderRepository.findAllByOrderByCreatedAtDesc();

        return orders.stream()
                .filter(o -> customerId == null || o.getCustomer().getId().equals(customerId))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, OrderStatus newStatus) {
        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        OrderStatus oldStatus = order.getStatus();
        if (oldStatus == newStatus) {
            return toResponse(order);
        }
        if (oldStatus == OrderStatus.CANCELLED || oldStatus == OrderStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot change status of a " + oldStatus + " order");
        }

        if (newStatus == OrderStatus.CANCELLED) {
            // Refund wallet & restore stock atomically
            Wallet wallet = walletRepository.findByUserIdForUpdate(order.getCustomer().getId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Customer wallet not found"));

            BigDecimal refund = order.getTotalAmount();
            if (refund.compareTo(BigDecimal.ZERO) > 0) {
                wallet.setBalance(wallet.getBalance().add(refund));
                walletRepository.save(wallet);

                transactionRepository.save(new WalletTransaction(
                        wallet,
                        TransactionType.CREDIT,
                        TransactionReason.ORDER_REFUND,
                        refund,
                        order.getId(),
                        "Full refund for cancelled order " + order.getOrderNumber()
                ));
            }

            for (OrderItem oi : order.getItems()) {
                FoodItem fi = foodItemRepository.findByIdForUpdate(oi.getFoodItem().getId()).orElse(null);
                if (fi != null) {
                    fi.setStockQuantity(fi.getStockQuantity() + oi.getQuantity());
                    foodItemRepository.save(fi);
                }
            }
        }

        order.setStatus(newStatus);
        order = orderRepository.save(order);

        OrderResponse response = toResponse(order);
        orderEventService.broadcastOrderUpdate(response);
        return response;
    }

    @Transactional
    public OrderResponse adminEditOrder(Long orderId, AdminEditOrderRequest req) {
        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot edit a " + order.getStatus() + " order");
        }

        Wallet wallet = walletRepository.findByUserIdForUpdate(order.getCustomer().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Customer wallet not found"));

        // Restore previous stock first
        for (OrderItem oldItem : order.getItems()) {
            FoodItem fi = foodItemRepository.findByIdForUpdate(oldItem.getFoodItem().getId()).orElse(null);
            if (fi != null) {
                fi.setStockQuantity(fi.getStockQuantity() + oldItem.getQuantity());
                foodItemRepository.save(fi);
            }
        }

        BigDecimal oldTotal = order.getTotalAmount();
        order.getItems().clear();

        BigDecimal calculatedTotal = BigDecimal.ZERO;
        for (AdminEditOrderItemInput input : req.items()) {
            FoodItem fi = foodItemRepository.findByIdForUpdate(input.foodItemId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Food item not found: " + input.foodItemId()));

            if (fi.getStockQuantity() < input.quantity()) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Insufficient stock for " + fi.getName() + " (available: " + fi.getStockQuantity() + ")");
            }

            fi.setStockQuantity(fi.getStockQuantity() - input.quantity());
            foodItemRepository.save(fi);

            BigDecimal unitPrice = input.customUnitPrice() != null ? input.customUnitPrice() : fi.getPrice();
            OrderItem newItem = new OrderItem(order, fi, fi.getName(), unitPrice, input.quantity());
            order.getItems().add(newItem);
            calculatedTotal = calculatedTotal.add(newItem.getSubtotal());
        }

        BigDecimal newTotal = req.overrideTotalAmount() != null ? req.overrideTotalAmount() : calculatedTotal;
        BigDecimal diff = newTotal.subtract(oldTotal);

        if (diff.compareTo(BigDecimal.ZERO) > 0) {
            if (wallet.getBalance().compareTo(diff) < 0) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Customer has insufficient wallet balance for additional charge of ₹" + diff);
            }
            wallet.setBalance(wallet.getBalance().subtract(diff));
            walletRepository.save(wallet);
            transactionRepository.save(new WalletTransaction(
                    wallet,
                    TransactionType.DEBIT,
                    TransactionReason.ADMIN_ADJUSTMENT,
                    diff,
                    order.getId(),
                    "Additional charge after admin edit on " + order.getOrderNumber()
            ));
        } else if (diff.compareTo(BigDecimal.ZERO) < 0) {
            BigDecimal refund = diff.abs();
            wallet.setBalance(wallet.getBalance().add(refund));
            walletRepository.save(wallet);
            transactionRepository.save(new WalletTransaction(
                    wallet,
                    TransactionType.CREDIT,
                    TransactionReason.ADMIN_ADJUSTMENT,
                    refund,
                    order.getId(),
                    "Refund after admin edit on " + order.getOrderNumber()
            ));
        }

        order.setTotalAmount(newTotal);
        if (req.notes() != null) {
            order.setNotes(req.notes());
        }
        order = orderRepository.save(order);

        OrderResponse response = toResponse(order);
        orderEventService.broadcastOrderUpdate(response);
        return response;
    }

    public AdminMetricsResponse getAdminMetrics() {
        List<Order> allOrders = orderRepository.findAllByOrderByCreatedAtDesc();

        BigDecimal totalRevenue = allOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long activeOrdersCount = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PLACED
                        || o.getStatus() == OrderStatus.PREPARING
                        || o.getStatus() == OrderStatus.READY)
                .count();

        long lowStockCount = foodItemRepository.findAll().stream()
                .filter(f -> f.isActive() && f.getStockQuantity() <= 5)
                .count();

        Map<Long, TopSellingItem> agg = new HashMap<>();
        for (Order o : allOrders) {
            if (o.getStatus() == OrderStatus.CANCELLED) continue;
            for (OrderItem oi : o.getItems()) {
                Long fid = oi.getFoodItem().getId();
                agg.merge(fid,
                        new TopSellingItem(fid, oi.getItemName(), oi.getQuantity(), oi.getSubtotal()),
                        (a, b) -> new TopSellingItem(
                                fid,
                                a.itemName(),
                                a.totalQuantitySold() + b.totalQuantitySold(),
                                a.totalRevenue().add(b.totalRevenue())
                        ));
            }
        }

        List<TopSellingItem> topSelling = agg.values().stream()
                .sorted(Comparator.comparingLong(TopSellingItem::totalQuantitySold).reversed())
                .limit(5)
                .toList();

        return new AdminMetricsResponse(totalRevenue, activeOrdersCount, lowStockCount, topSelling);
    }

    private String generateOrderNumber() {
        int rand = ThreadLocalRandom.current().nextInt(1000, 9999);
        return "ORD-" + (Instant.now().toEpochMilli() % 100000) + "-" + rand;
    }

    public OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(oi -> new OrderItemResponse(
                        oi.getId(),
                        oi.getFoodItem().getId(),
                        oi.getItemName(),
                        oi.getUnitPrice(),
                        oi.getQuantity(),
                        oi.getSubtotal()
                ))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomer().getId(),
                order.getCustomer().getName(),
                order.getCustomer().getEmail(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getNotes(),
                itemResponses,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
