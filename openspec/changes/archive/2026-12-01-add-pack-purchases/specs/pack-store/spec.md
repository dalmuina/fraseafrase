## MODIFIED Requirements

### Requirement: Paquete bloqueado a la venta

Con las compras disponibles, un paquete sin derecho ni compra pendiente y con oferta MUST mostrarse bloqueado: con una
casilla de selección y su precio, en la moneda de la oferta, con los decimales por defecto de esa moneda y con el
formato del idioma de la interfaz.

#### Scenario: Precio de un paquete bloqueado en español

- **GIVEN** la interfaz en español, las compras disponibles y `p1` sin derecho con una oferta de 990000 micros en `EUR`
- **WHEN** se abre la tienda
- **THEN** la tarjeta de `p1` muestra una casilla sin marcar y el precio "0,99 €"

#### Scenario: Precio de un paquete bloqueado en inglés

- **GIVEN** la interfaz en inglés (`en-GB`), las compras disponibles y `p1` sin derecho con una oferta de 990000 micros
  en `EUR`
- **WHEN** se abre la tienda
- **THEN** la tarjeta de `p1` muestra el precio "€0.99"

#### Scenario: Precio en una moneda sin decimales

- **GIVEN** la interfaz en español, las compras disponibles y `p1` sin derecho con una oferta de 120000000 micros en
  `JPY`
- **WHEN** se abre la tienda
- **THEN** el precio de la tarjeta de `p1` muestra el importe "120" sin ninguna coma decimal ni decimales
