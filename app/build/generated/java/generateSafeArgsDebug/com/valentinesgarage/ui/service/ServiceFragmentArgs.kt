package com.valentinesgarage.ui.service

import android.os.Bundle
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavArgs
import java.lang.IllegalArgumentException
import kotlin.String
import kotlin.jvm.JvmStatic

public data class ServiceFragmentArgs(
  public val checkInId: String,
  public val truckPlate: String,
) : NavArgs {
  public fun toBundle(): Bundle {
    val result = Bundle()
    result.putString("checkInId", this.checkInId)
    result.putString("truckPlate", this.truckPlate)
    return result
  }

  public fun toSavedStateHandle(): SavedStateHandle {
    val result = SavedStateHandle()
    result.set("checkInId", this.checkInId)
    result.set("truckPlate", this.truckPlate)
    return result
  }

  public companion object {
    @JvmStatic
    public fun fromBundle(bundle: Bundle): ServiceFragmentArgs {
      bundle.setClassLoader(ServiceFragmentArgs::class.java.classLoader)
      val __checkInId : String?
      if (bundle.containsKey("checkInId")) {
        __checkInId = bundle.getString("checkInId")
        if (__checkInId == null) {
          throw IllegalArgumentException("Argument \"checkInId\" is marked as non-null but was passed a null value.")
        }
      } else {
        throw IllegalArgumentException("Required argument \"checkInId\" is missing and does not have an android:defaultValue")
      }
      val __truckPlate : String?
      if (bundle.containsKey("truckPlate")) {
        __truckPlate = bundle.getString("truckPlate")
        if (__truckPlate == null) {
          throw IllegalArgumentException("Argument \"truckPlate\" is marked as non-null but was passed a null value.")
        }
      } else {
        throw IllegalArgumentException("Required argument \"truckPlate\" is missing and does not have an android:defaultValue")
      }
      return ServiceFragmentArgs(__checkInId, __truckPlate)
    }

    @JvmStatic
    public fun fromSavedStateHandle(savedStateHandle: SavedStateHandle): ServiceFragmentArgs {
      val __checkInId : String?
      if (savedStateHandle.contains("checkInId")) {
        __checkInId = savedStateHandle["checkInId"]
        if (__checkInId == null) {
          throw IllegalArgumentException("Argument \"checkInId\" is marked as non-null but was passed a null value")
        }
      } else {
        throw IllegalArgumentException("Required argument \"checkInId\" is missing and does not have an android:defaultValue")
      }
      val __truckPlate : String?
      if (savedStateHandle.contains("truckPlate")) {
        __truckPlate = savedStateHandle["truckPlate"]
        if (__truckPlate == null) {
          throw IllegalArgumentException("Argument \"truckPlate\" is marked as non-null but was passed a null value")
        }
      } else {
        throw IllegalArgumentException("Required argument \"truckPlate\" is missing and does not have an android:defaultValue")
      }
      return ServiceFragmentArgs(__checkInId, __truckPlate)
    }
  }
}
