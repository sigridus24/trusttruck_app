package com.valentinesgarage.ui.navigation

object Routes {
    const val LoginRoute = "login"
    const val AdminDashboardRoute = "admin_dashboard"
    const val MechanicTaskBoardRoute = "mechanic_task_board"
    const val CheckInRoute = "check_in"
    const val VehicleDetailRoute = "vehicle_detail/{vehicleId}"

    fun createVehicleDetailRoute(vehicleId: String) = "vehicle_detail/$vehicleId"
}
