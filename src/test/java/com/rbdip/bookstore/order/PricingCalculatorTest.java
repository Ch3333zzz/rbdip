package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PricingCalculatorTest {

    private final PricingCalculator calculator = new PricingCalculator();

    @ParameterizedTest
    @CsvSource({
            "1, 10.00",
            "9, 90.00",
            "10, 100.00",
            "11, 104.50",
            "12, 114.00"
    })
    void appliesBulkDiscountOnlyAboveThreshold(
            int quantity, String expected) {

        BigDecimal total = calculator.calculateOrderTotal(
                List.of(item("10.00", quantity)),
                "regular",
                null);

        assertThat(total).isEqualTo(new BigDecimal(expected));
    }

    @ParameterizedTest
    @CsvSource({
            "regular, 100.00",
            "vip, 90.00",
            "wholesale, 85.00",
            "unknown, 100.00"
    })
    void appliesCustomerDiscount(
            String customerType, String expected) {

        BigDecimal total = calculator.calculateOrderTotal(
                List.of(item("100.00", 1)),
                customerType,
                null);

        assertThat(total).isEqualTo(new BigDecimal(expected));
    }

    @ParameterizedTest
    @CsvSource({
            "SAVE10, 90.00",
            "SAVE20PERCENT, 80.00",
            "UNKNOWN, 100.00"
    })
    void appliesCouponDiscount(
            String couponCode, String expected) {

        BigDecimal total = calculator.calculateOrderTotal(
                List.of(item("100.00", 1)),
                "regular",
                couponCode);

        assertThat(total).isEqualTo(new BigDecimal(expected));
    }

    @ParameterizedTest
    @CsvSource({
            "5.00, 0.00",
            "9.99, 0.00",
            "10.00, 0.00",
            "10.01, 0.01"
    })
    void preventsNegativeTotal(
            String price, String expected) {

        BigDecimal total = calculator.calculateOrderTotal(
                List.of(item(price, 1)),
                "regular",
                "SAVE10");

        assertThat(total).isEqualTo(new BigDecimal(expected));
    }

    @ParameterizedTest
    @CsvSource({
            "999.99, 999.99",
            "1000.00, 1000.00",
            "1000.01, 980.01",
            "1200.00, 1176.00"
    })
    void appliesLargeOrderDiscountOnlyAboveThreshold(
            String price, String expected) {

        BigDecimal total = calculator.calculateOrderTotal(
                List.of(item(price, 1)),
                "regular",
                null);

        assertThat(total).isEqualTo(new BigDecimal(expected));
    }

    @Test
    void appliesCustomerDiscountBeforeFixedCoupon() {
        BigDecimal total = calculator.calculateOrderTotal(
                List.of(item("100.00", 1)),
                "vip",
                "SAVE10");

        assertThat(total).isEqualTo(new BigDecimal("80.00"));
    }

    @Test
    void appliesLargeOrderDiscountAfterCustomerDiscount() {
        BigDecimal total = calculator.calculateOrderTotal(
                List.of(item("1100.00", 1)),
                "vip",
                null);

        assertThat(total).isEqualTo(new BigDecimal("990.00"));
    }

    @Test
    void appliesLargeOrderDiscountAfterCoupon() {
        BigDecimal total = calculator.calculateOrderTotal(
                List.of(item("1005.00", 1)),
                "regular",
                "SAVE10");

        assertThat(total).isEqualTo(new BigDecimal("995.00"));
    }

    @Test
    void calculatesMultipleOrderLines() {
        BigDecimal total = calculator.calculateOrderTotal(
                List.of(
                        item("10.00", 2),
                        item("20.00", 11)),
                "regular",
                null);

        assertThat(total).isEqualTo(new BigDecimal("229.00"));
    }

    @Test
    void roundsTotalUsingHalfUp() {
        BigDecimal total = calculator.calculateOrderTotal(
                List.of(item("10.05", 1)),
                "vip",
                null);

        assertThat(total).isEqualTo(new BigDecimal("9.05"));
    }

    @Test
    void returnsZeroForEmptyOrder() {
        BigDecimal total = calculator.calculateOrderTotal(
                List.of(),
                "regular",
                null);

        assertThat(total).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void handlesNullCustomerTypeAndCoupon() {
        BigDecimal total = calculator.calculateOrderTotal(
                List.of(item("100.00", 1)),
                null,
                null);

        assertThat(total).isEqualTo(new BigDecimal("100.00"));
    }

    private PricingCalculator.LineItem item(
            String price, int quantity) {

        return new PricingCalculator.LineItem(
                new BigDecimal(price),
                quantity);
    }
}
