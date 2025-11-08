package com.example.runway_backend.service

import com.example.runway_backend.dto.MetricsResponse
import com.example.runway_backend.model.Transaction
import com.example.runway_backend.repository.TransactionRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Service
class TransactionService(
    private val transactionRepository: TransactionRepository
) {
    private val logger = LoggerFactory.getLogger(TransactionService::class.java)

    @Transactional
    fun saveTransactions(transactions: List<Transaction>): List<Transaction> {
        logger.info("Saving ${transactions.size} transactions")
        val saved = transactionRepository.saveAll(transactions)
        logger.info("Successfully saved ${saved.size} transactions")
        return saved
    }

    fun calculateMetrics(currentBalance: BigDecimal, months: Int = 3): MetricsResponse {
        logger.info("Calculating metrics with currentBalance=$currentBalance, months=$months")
        
        val allTransactions = transactionRepository.findAll()
        
        if (allTransactions.isEmpty()) {
            logger.warn("No transactions found, returning zero metrics")
            return MetricsResponse(
                totalExpenses = BigDecimal.ZERO,
                totalRevenue = BigDecimal.ZERO,
                monthlyBurnRate = BigDecimal.ZERO,
                cashRunway = BigDecimal.ZERO
            )
        }

        // Calculate total expenses (negative amounts) and total revenue (positive amounts)
        val totalExpenses = allTransactions
            .filter { it.amount < BigDecimal.ZERO }
            .sumOf { it.amount.abs() }
        
        val totalRevenue = allTransactions
            .filter { it.amount > BigDecimal.ZERO }
            .sumOf { it.amount }

        // Calculate monthly burn rate (average expenses over last N months)
        val monthlyBurnRate = calculateMonthlyBurnRate(months)

        // Calculate cash runway: currentBalance / monthlyBurnRate
        val cashRunway = if (monthlyBurnRate > BigDecimal.ZERO) {
            currentBalance.divide(monthlyBurnRate, 2, RoundingMode.HALF_UP)
        } else {
            logger.warn("Monthly burn rate is zero, cannot calculate cash runway")
            BigDecimal.ZERO
        }

        logger.info("Metrics calculated: totalExpenses=$totalExpenses, totalRevenue=$totalRevenue, monthlyBurnRate=$monthlyBurnRate, cashRunway=$cashRunway")

        return MetricsResponse(
            totalExpenses = totalExpenses,
            totalRevenue = totalRevenue,
            monthlyBurnRate = monthlyBurnRate,
            cashRunway = cashRunway
        )
    }

    private fun calculateMonthlyBurnRate(months: Int): BigDecimal {
        val now = LocalDate.now()
        val startDate = now.minusMonths(months.toLong()).withDayOfMonth(1)
        val endDate = now

        val recentTransactions = transactionRepository.findByDateBetween(startDate, endDate)
        
        if (recentTransactions.isEmpty()) {
            logger.warn("No transactions found in the last $months months")
            return BigDecimal.ZERO
        }

        // Get expenses (negative amounts) from recent transactions
        val expenses = recentTransactions
            .filter { it.amount < BigDecimal.ZERO }
            .map { it.amount.abs() }

        if (expenses.isEmpty()) {
            logger.warn("No expenses found in the last $months months")
            return BigDecimal.ZERO
        }

        // Calculate total expenses in the period
        val totalExpenses = expenses.sumOf { it }

        // Calculate number of months in the period
        val monthsInPeriod = ChronoUnit.MONTHS.between(startDate, endDate).coerceAtLeast(1)

        // Average monthly burn rate
        val monthlyBurnRate = totalExpenses.divide(
            BigDecimal(monthsInPeriod),
            2,
            RoundingMode.HALF_UP
        )

        logger.info("Calculated monthly burn rate: $monthlyBurnRate (from ${expenses.size} expenses over $monthsInPeriod months)")

        return monthlyBurnRate
    }
}

