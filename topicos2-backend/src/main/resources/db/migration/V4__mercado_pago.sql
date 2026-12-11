ALTER TABLE compra
    ADD COLUMN mercado_pago_payment_id varchar(64),
    ADD COLUMN mercado_pago_status varchar(30),
    ADD COLUMN mercado_pago_aprovado_em timestamp with time zone;

CREATE UNIQUE INDEX uk_compra_mercado_pago_payment_id
    ON compra (mercado_pago_payment_id)
    WHERE mercado_pago_payment_id IS NOT NULL;

UPDATE compra
SET pix_copia_e_cola = NULL
WHERE mercado_pago_payment_id IS NULL;
