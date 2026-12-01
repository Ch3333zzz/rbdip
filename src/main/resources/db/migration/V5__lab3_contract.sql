DROP TRIGGER trg_sync_customer_names ON customers;

DROP FUNCTION sync_customer_names();

ALTER TABLE customers
    DROP CONSTRAINT uq_customer_contacts;

ALTER TABLE customers
    ADD CONSTRAINT uq_customer_contacts
        UNIQUE NULLS NOT DISTINCT (
            first_name,
            last_name,
            address,
            phone
        );

ALTER TABLE customers
    DROP COLUMN full_name;
