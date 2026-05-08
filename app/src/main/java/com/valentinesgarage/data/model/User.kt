package com.valentinesgarage.data.model
 
data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "MECHANIC" // "ADMIN" or "MECHANIC"
)
