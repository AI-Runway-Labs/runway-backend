package com.example.runway_backend.controller

import com.example.runway_backend.dto.MetricsResponse
import com.example.runway_backend.service.TransactionService
import com.example.runway_backend.util.CsvParser
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import java.math.BigDecimal

@RestController
@RequestMapping("/api")
class TransactionController(
    private val transactionService: TransactionService
) {
    private val logger = LoggerFactory.getLogger(TransactionController::class.java)

    @PostMapping("/upload")
    fun uploadCsv(@RequestParam("file") file: MultipartFile): ResponseEntity<Map<String, Any>> {
        logger.info("Received CSV upload request: filename=${file.originalFilename}, size=${file.size}")

        if (file.isEmpty) {
            logger.warn("Received empty file")
            return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(mapOf("error" to "File is empty"))
        }

        val filename = file.originalFilename
        if (filename == null || !filename.endsWith(".csv", ignoreCase = true)) {
            logger.warn("Received non-CSV file: $filename")
            return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(mapOf("error" to "File must be a CSV file"))
        }

        try {
            val csvContent = String(file.bytes, Charsets.UTF_8)
            val transactions = CsvParser.parseCsv(csvContent)
            val savedTransactions = transactionService.saveTransactions(transactions)

            logger.info("Successfully uploaded and saved ${savedTransactions.size} transactions")
            return ResponseEntity.ok(
                mapOf(
                    "message" to "CSV uploaded successfully",
                    "transactionsSaved" to savedTransactions.size
                )
            )
        } catch (e: Exception) {
            logger.error("Error processing CSV file: ${e.message}", e)
            throw e // Let GlobalExceptionHandler handle it
        }
    }

    @GetMapping("/metrics")
    fun getMetrics(
        @RequestParam("currentBalance") currentBalanceStr: String?,
        @RequestParam("months", required = false, defaultValue = "3") months: Int?
    ): ResponseEntity<MetricsResponse> {
        logger.info("Received metrics request: currentBalance=$currentBalanceStr, months=$months")

        if (currentBalanceStr.isNullOrBlank()) {
            logger.warn("Missing required parameter: currentBalance")
            throw IllegalArgumentException("currentBalance parameter is required")
        }

        val currentBalance = try {
            BigDecimal(currentBalanceStr)
        } catch (e: NumberFormatException) {
            logger.warn("Invalid currentBalance format: $currentBalanceStr")
            throw IllegalArgumentException("currentBalance must be a valid number", e)
        }

        if (currentBalance < BigDecimal.ZERO) {
            logger.warn("Negative currentBalance provided: $currentBalance")
            throw IllegalArgumentException("currentBalance must be non-negative")
        }

        val monthsToUse = months?.takeIf { it > 0 } ?: 3

        val metrics = transactionService.calculateMetrics(currentBalance, monthsToUse)
        logger.info("Returning metrics: $metrics")

        return ResponseEntity.ok(metrics)
    }
}

