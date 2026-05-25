package com.itam.itam.agent;

/** Delivery lifecycle for commands issued to endpoint agents. */
public enum AgentCommandStatus {
    PENDING, DELIVERED, COMPLETED, FAILED, CANCELLED
}
