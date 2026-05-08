package com.valentinesgarage
 
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
import org.junit.Assert.*
import org.junit.Test
 
class ModelTest {
 
    @Test
    fun truckCheckIn_defaultStatus_isPending() {
        val checkIn = TruckCheckIn(truckPlate = "N 123 WB")
        assertEquals("PENDING", checkIn.status)
    }
 
    @Test
    fun serviceTask_defaultIsCompleted_isFalse() {
        val task = ServiceTask(taskName = "Oil Change")
        assertFalse(task.isCompleted)
    }
 
    @Test
    fun truckCheckIn_kmDriven_storedCorrectly() {
        val checkIn = TruckCheckIn(kmDriven = 125000L)
        assertEquals(125000L, checkIn.kmDriven)
    }
 
    @Test
    fun serviceTask_copyWithCompletion_updatesFields() {
        val task = ServiceTask(taskName = "Brake Check", isCompleted = false)
        val updated = task.copy(
            isCompleted = true,
            completedByName = "John",
            notes = "Pads replaced"
        )
        assertTrue(updated.isCompleted)
        assertEquals("John", updated.completedByName)
        assertEquals("Pads replaced", updated.notes)
    }
 
    @Test
    fun truckPlate_uppercase_trimmed() {
        val plate = "  n 456 wb  ".trim().uppercase()
        assertEquals("N 456 WB", plate)
    }
}
