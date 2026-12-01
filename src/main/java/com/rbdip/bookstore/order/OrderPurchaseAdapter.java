package com.rbdip.bookstore.order;

import com.rbdip.bookstore.review.PurchaseLookup;
import org.springframework.stereotype.Component;

@Component
public class OrderPurchaseAdapter implements PurchaseLookup {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public OrderPurchaseAdapter(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    @Override
    public boolean hasPurchaseData() {
        return orderRepository.count() > 0
                && orderItemRepository.count() > 0;
    }
}
