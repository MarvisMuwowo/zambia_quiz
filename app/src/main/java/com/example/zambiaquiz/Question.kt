package com.example.zambiaquiz

data class Question(
    val id: Int,
    val category: String,
    val difficulty: String,
    val question: String,
    val options: List<String>,
    val answer: String
)