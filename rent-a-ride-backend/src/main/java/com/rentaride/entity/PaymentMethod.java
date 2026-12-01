package com.rentaride.entity;

/** Only the method type is stored. Card numbers, CVVs or UPI PINs are never accepted or stored. */
public enum PaymentMethod { UPI, CARD, NET_BANKING, WALLET }
