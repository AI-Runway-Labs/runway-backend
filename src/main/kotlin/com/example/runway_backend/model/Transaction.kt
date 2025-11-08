package com.example.runway_backend.model

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.LocalDate

@Entity
@Table(name = "transactions")
data class Transaction(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false)
    val date: LocalDate,

    @Column(nullable = false)
    val category: String,

    @Column(nullable = false)
    val department: String,

    @Column(nullable = false, precision = 19, scale = 2)
    val amount: BigDecimal,

    @Column(nullable = false)
    val currency: String,

    @Column(nullable = false)
    val paymentMethod: String,

    @Column(nullable = false)
    val account: String,

    @Column(nullable = true)
    val notes: String? = null
)

