package com.valentinesgarage.ui.main

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object Dashboard : Screen("dashboard")
    object CheckIn : Screen("check_in")
    object Service : Screen("service/{checkInId}/{truckPlate}") {
        fun createRoute(checkInId: String, truckPlate: String) = "service/$checkInId/$truckPlate"
    }
    object CheckOut : Screen("check_out/{jobCardId}") {
        fun createRoute(jobCardId: String) = "check_out/$jobCardId"
    }
    object Reports : Screen("reports")
    object Profile : Screen("profile")
    object MyActivity : Screen("my_activity")
    object KmHistory : Screen("km_history/{plate}") {
        fun createRoute(plate: String) = "km_history/$plate"
    }
    object EmployeeReport : Screen("employee_report")
}
