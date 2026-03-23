package com.example.recipesapp.data.db.entity

data class Comment(
    val id: Int,
    val recipeId: String,
    val username: String,
    val commentText: String,
    val date: String
)