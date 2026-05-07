package com.valentinesgarage.ui.dashboard

import android.os.Bundle
import androidx.`annotation`.CheckResult
import androidx.navigation.ActionOnlyNavDirections
import androidx.navigation.NavDirections
import com.valentinesgarage.R
import kotlin.Int
import kotlin.String

public class DashboardFragmentDirections private constructor() {
  private data class ActionDashboardToService(
    public val checkInId: String,
    public val truckPlate: String,
  ) : NavDirections {
    public override val actionId: Int = R.id.action_dashboard_to_service

    public override val arguments: Bundle
      get() {
        val result = Bundle()
        result.putString("checkInId", this.checkInId)
        result.putString("truckPlate", this.truckPlate)
        return result
      }
  }

  public companion object {
    @CheckResult
    public fun actionDashboardToCheckIn(): NavDirections = ActionOnlyNavDirections(R.id.action_dashboard_to_checkIn)

    @CheckResult
    public fun actionDashboardToService(checkInId: String, truckPlate: String): NavDirections = ActionDashboardToService(checkInId, truckPlate)
  }
}
