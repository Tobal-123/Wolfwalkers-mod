package com.example.wolfwalkers.trader;

/** Un comerciante errante: lo implementan las dos entidades (aldeano y Wolfwalker) para compartir el mismo viaje. */
public interface Traveler {
    TravelerState travelState();

    /** true = cultura Wolfwalker (carpa de pieles y fogata); false = aldeana (carpa a rayas y barriles). */
    boolean isWolfwalkerCulture();
}
