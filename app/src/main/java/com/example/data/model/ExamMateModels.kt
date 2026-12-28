package com.example.data.model

data class GeneratedQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class GeneratedFlashcardDraft(
    val question: String,
    val answer: String,
    val difficulty: String
)
