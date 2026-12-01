ALTER TABLE customers
    ADD COLUMN first_name VARCHAR(255),
    ADD COLUMN last_name VARCHAR(255);

CREATE FUNCTION sync_customer_names()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    separator INTEGER;
    use_full_name BOOLEAN;
BEGIN
    use_full_name := NEW.full_name IS NOT NULL;

    IF TG_OP = 'UPDATE' THEN
        use_full_name :=
            NEW.full_name IS DISTINCT FROM OLD.full_name
            OR NEW.first_name IS NULL
            OR NEW.last_name IS NULL;
    END IF;

    IF use_full_name THEN
        separator := POSITION(' ' IN NEW.full_name);

        IF separator > 0
            AND separator < LENGTH(NEW.full_name) THEN
            NEW.first_name :=
                SUBSTRING(NEW.full_name FROM 1 FOR separator - 1);

            NEW.last_name :=
                SUBSTRING(NEW.full_name FROM separator + 1);
        ELSE
            NEW.first_name := NEW.full_name;
            NEW.last_name := '';
        END IF;
    ELSE
        NEW.full_name := NEW.first_name ||
            CASE
                WHEN NEW.last_name = '' THEN ''
                ELSE ' ' || NEW.last_name
            END;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_sync_customer_names
BEFORE INSERT OR UPDATE ON customers
FOR EACH ROW
EXECUTE FUNCTION sync_customer_names();
