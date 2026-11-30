package com.rbdip.bookstore.order;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * God-класс: валидация, расчёт цены, персистентность и "уведомление
 * клиента" смешаны в одном методе. Цель для рефакторинга по SRP в ЛР1.
 */
@Service
public class OrderService {

    private static final String DEFAULT_CUSTOMER_TYPE = "regular";

    private final OrderValidator orderValidator;
    private final PricingCalculator pricingCalculator;
    private final OrderPersistence orderPersistence;
    private final OrderNotifier orderNotifier;

    public OrderService(
            OrderValidator orderValidator,
            PricingCalculator pricingCalculator,
            OrderPersistence orderPersistence,
            OrderNotifier orderNotifier) {
        this.orderValidator = orderValidator;
        this.pricingCalculator = pricingCalculator;
        this.orderPersistence = orderPersistence;
        this.orderNotifier = orderNotifier;
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        List<OrderLine> lines = orderValidator.validateAndResolve(request);

        BigDecimal total = calculateTotal(request, lines);

        Order order = orderPersistence.save(request, lines);

        orderNotifier.sendConfirmation(
                request.customerFullName(),
                order.getId(),
                total);

        return order;
    }

    private BigDecimal calculateTotal(
            CreateOrderRequest request,
            List<OrderLine> lines) {

        List<PricingCalculator.LineItem> pricingItems = lines.stream()
                .map(line -> new PricingCalculator.LineItem(
                        line.product().getPrice(),
                        line.quantity()))
                .toList();

        String customerType = request.customerType() == null
                ? DEFAULT_CUSTOMER_TYPE
                : request.customerType();

        return pricingCalculator.calculateOrderTotal(
                pricingItems,
                customerType,
                request.couponCode());
    }
}
