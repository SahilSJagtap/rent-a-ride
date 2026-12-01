package com.rentaride.entity;

/** INITIATED = amount reserved for the vendor; PAID = confirmed; FAILED = reservation released (can be retried). */
public enum PayoutStatus { INITIATED, PAID, FAILED }
