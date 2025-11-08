package com.example.runway_backend.dto

import java.math.BigDecimal

data class MetricsResponse(
    val totalExpenses: BigDecimal,
    val totalRevenue: BigDecimal,
    val monthlyBurnRate: BigDecimal,
    val cashRunway: BigDecimal // in months
)

