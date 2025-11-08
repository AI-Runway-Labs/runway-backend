package com.example.runway_backend.util

import com.example.runway_backend.exception.InvalidCsvException
import com.example.runway_backend.model.Transaction
import org.slf4j.LoggerFactory
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

object CsvParser {
    private val logger = LoggerFactory.getLogger(CsvParser::class.java)
    
    private val dateFormatters = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
        DateTimeFormatter.ofPattern("MM/dd/yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("yyyy/MM/dd")
    )

    fun parseCsv(csvContent: String): List<Transaction> {
        val lines = csvContent.lines().filter { it.isNotBlank() }
        
        if (lines.isEmpty()) {
            throw InvalidCsvException("CSV file is empty")
        }

        val headerLine = lines[0].trim()
        val expectedHeader = "Date,Category,Department,Amount,Currency,Payment Method,Account,Notes"
        
        if (!headerLine.equals(expectedHeader, ignoreCase = true)) {
            logger.warn("CSV header may not match expected format. Expected: $expectedHeader, Got: $headerLine")
        }

        val transactions = mutableListOf<Transaction>()
        
        for (i in 1 until lines.size) {
            val line = lines[i].trim()
            if (line.isEmpty()) continue
            
            try {
                val transaction = parseLine(line, i + 1)
                transactions.add(transaction)
            } catch (e: Exception) {
                logger.error("Error parsing line ${i + 1}: $line", e)
                throw InvalidCsvException("Error parsing line ${i + 1}: ${e.message}", e)
            }
        }

        logger.info("Successfully parsed ${transactions.size} transactions from CSV")
        return transactions
    }

    private fun parseLine(line: String, lineNumber: Int): Transaction {
        val columns = parseCsvLine(line)
        
        if (columns.size < 7) {
            throw InvalidCsvException("Line $lineNumber: Expected at least 7 columns, got ${columns.size}")
        }

        val date = parseDate(columns[0].trim(), lineNumber)
        val category = columns[1].trim().takeIf { it.isNotBlank() } 
            ?: throw InvalidCsvException("Line $lineNumber: Category cannot be empty")
        val department = columns[2].trim().takeIf { it.isNotBlank() }
            ?: throw InvalidCsvException("Line $lineNumber: Department cannot be empty")
        val amount = parseAmount(columns[3].trim(), lineNumber)
        val currency = columns[4].trim().takeIf { it.isNotBlank() }
            ?: throw InvalidCsvException("Line $lineNumber: Currency cannot be empty")
        val paymentMethod = columns[5].trim().takeIf { it.isNotBlank() }
            ?: throw InvalidCsvException("Line $lineNumber: Payment Method cannot be empty")
        val account = columns[6].trim().takeIf { it.isNotBlank() }
            ?: throw InvalidCsvException("Line $lineNumber: Account cannot be empty")
        val notes = columns.getOrNull(7)?.trim()?.takeIf { it.isNotBlank() }

        return Transaction(
            date = date,
            category = category,
            department = department,
            amount = amount,
            currency = currency,
            paymentMethod = paymentMethod,
            account = account,
            notes = notes
        )
    }

    private fun parseCsvLine(line: String): List<String> {
        val columns = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        
        while (i < line.length) {
            val char = line[i]
            
            when {
                char == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        // Escaped quote
                        current.append('"')
                        i += 2 // Skip both quotes
                        continue
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                char == ',' && !inQuotes -> {
                    columns.add(current.toString())
                    current.clear()
                }
                else -> current.append(char)
            }
            i++
        }
        columns.add(current.toString())
        
        return columns
    }

    private fun parseDate(dateStr: String, lineNumber: Int): LocalDate {
        if (dateStr.isBlank()) {
            throw InvalidCsvException("Line $lineNumber: Date cannot be empty")
        }

        for (formatter in dateFormatters) {
            try {
                return LocalDate.parse(dateStr, formatter)
            } catch (e: DateTimeParseException) {
                // Try next formatter
            }
        }

        throw InvalidCsvException("Line $lineNumber: Unable to parse date '$dateStr'. Expected format: yyyy-MM-dd")
    }

    private fun parseAmount(amountStr: String, lineNumber: Int): BigDecimal {
        if (amountStr.isBlank()) {
            throw InvalidCsvException("Line $lineNumber: Amount cannot be empty")
        }

        try {
            // Remove currency symbols and whitespace, handle negative amounts
            val cleaned = amountStr.replace(Regex("[^0-9.\\-]"), "")
            return BigDecimal(cleaned)
        } catch (e: NumberFormatException) {
            throw InvalidCsvException("Line $lineNumber: Unable to parse amount '$amountStr'", e)
        }
    }
}

