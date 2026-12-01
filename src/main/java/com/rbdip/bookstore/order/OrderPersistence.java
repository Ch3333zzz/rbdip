package com.rbdip.bookstore.order;

import java.util.List;
import org.springframework.stereotype.Component;

import com.rbdip.bookstore.customer.Customer;
import com.rbdip.bookstore.customer.CustomerRepository;

@Component
public class OrderPersistence {

    private static final String INITIAL_STATUS = "new";

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CustomerRepository customerRepository;

    public OrderPersistence(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            CustomerRepository customerRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.customerRepository = customerRepository;
    }

    public Order save(
            CreateOrderRequest request,
            List<OrderLine> lines) {

        Customer customer = findOrCreateCustomer(request);

        Order order = orderRepository.save(
                new Order(customer, INITIAL_STATUS));

        for (OrderLine line : lines) {
            orderItemRepository.save(
                    new OrderItem(
                            order.getId(),
                            line.product(),
                            line.quantity()));
        }

        return order;
    }

    private Customer findOrCreateCustomer(CreateOrderRequest request) {
        Customer customer = new Customer(
                request.customerFullName(),
                request.customerAddress(),
                request.customerPhone());

        return customerRepository
                .findByFirstNameAndLastNameAndAddressAndPhone(
                        customer.getFirstName(),
                        customer.getLastName(),
                        customer.getAddress(),
                        customer.getPhone())
                .orElseGet(() -> customerRepository.save(customer));
    }

}
