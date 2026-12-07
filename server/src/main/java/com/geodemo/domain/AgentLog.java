package com.geodemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
public class AgentLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public Long brandId;
    public Long accountId;
    public Instant createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    public String task;
    public String outcome;
    public long latencyMs;

    @Column(length = 1000)
    public String prompt;
    @Column(columnDefinition = "text")
    public String reply;
    @Column(columnDefinition = "text")
    public String evidenceJson;
}
