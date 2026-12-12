package com.dyma.Tennis.services;

public class PlayerDataRetrievalException extends RuntimeException {

    public PlayerDataRetrievalException(Exception e){
        super("Could not retrieve Player Data", e);
    }
}
