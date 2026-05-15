package com.valentinesgarage.util

object AppConstants {
    enum class Status(val value: String) {
        PENDING("PENDING"),
        IN_PROGRESS("IN_PROGRESS"),
        AWAITING_PARTS("AWAITING_PARTS"),
        COMPLETE("COMPLETE"),
        CHECKED_OUT("CHECKED_OUT")
    }
}
