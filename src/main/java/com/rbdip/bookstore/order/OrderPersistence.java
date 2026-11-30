package com.rbdip.bookstore.order;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class OrderPersistence {

    private static final String INITIAL_STATUS = "new";

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public OrderPersistence(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public Order save(
            CreateOrderRequest request,
            List<OrderLine> lines) {

        Order order = new Order(
                request.customerFullName(),
                request.customerAddress(),
                request.customerPhone(),
                INITIAL_STATUS);

        order = orderRepository.save(order);

        for (OrderLine line : lines) {
            OrderItem item = new OrderItem(
                    order.getId(),
                    line.product().getName(),
                    line.product().getPrice(),
                    line.quantity());

            orderItemRepository.save(item);
        }

        return order;
    }
}
