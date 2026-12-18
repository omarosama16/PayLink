ALTER TABLE bill_inquiries
    ADD COLUMN payment_id UUID UNIQUE REFERENCES payments(id);

