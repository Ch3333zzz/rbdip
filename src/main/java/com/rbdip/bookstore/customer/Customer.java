package com.rbdip.bookstore.customer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(length = 500)
    private String address;

    @Column(length = 50)
    private String phone;

    protected Customer() {
    }

    public Customer(String fullName, String address, String phone) {
        int separator = fullName.indexOf(' ');

        if (separator >= 0 && separator < fullName.length() - 1) {
            this.firstName = fullName.substring(0, separator);
            this.lastName = fullName.substring(separator + 1);
        } else {
            this.firstName = fullName;
            this.lastName = "";
        }

        this.address = address;
        this.phone = phone;
    }

    public Long getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFullName() {
        return lastName.isEmpty()
                ? firstName
                : firstName + " " + lastName;
    }

    public String getAddress() {
        return address;
    }

    public String getPhone() {
        return phone;
    }
}
