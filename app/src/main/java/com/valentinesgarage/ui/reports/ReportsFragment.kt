package com.valentinesgarage.ui.reports
 
import android.os.Bundle
import android.view.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.databinding.FragmentReportsBinding
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import com.valentinesgarage.util.Resource
import java.text.SimpleDateFormat
import java.util.Locale
 
class ReportsFragment : Fragment() {
 
    private var _binding: FragmentReportsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TruckViewModel by activityViewModels()
 
    override fun onCreateView(inflater: LayoutInflater,
                              container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentReportsBinding.inflate(inflater, container, false)
        return binding.root
    }
 
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnRefresh.setOnClickListener { viewModel.loadReportData() }
        viewModel.loadReportData()
 
        viewModel.reportData.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.tvReport.text = "Loading..."
                is Resource.Error   -> binding.tvReport.text = "Error: ${state.message}"
                is Resource.Success -> buildReport(state.data)
            }
        }
    }
 
    private fun buildReport(data: Pair<List<TruckCheckIn>, List<ServiceTask>>) {
        val (checkIns, tasks) = data
        val sdf = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())
        val sb = StringBuilder()
 
        sb.appendLine("=== VEHICLE CHECK-IN REPORT ===")
        sb.appendLine("Total check-ins: ${checkIns.size}")
        sb.appendLine()
 
        // Per vehicle section
        checkIns.forEach { ci ->
            val vehicleTasks = tasks.filter { it.checkInId == ci.id }
            val done = vehicleTasks.count { it.isCompleted }
            sb.appendLine("Truck: ${ci.truckPlate}")
            sb.appendLine("  Driver: ${ci.driverName}")
            sb.appendLine("  KM at check-in: ${ci.kmDriven}")
            sb.appendLine("  Condition: ${ci.condition} - ${ci.conditionNotes}")
            sb.appendLine("  Checked in by: ${ci.checkedInByName}")
            sb.appendLine("  Check-in time: ${sdf.format(ci.checkInTime.toDate())}")
            sb.appendLine("  Tasks: $done/${vehicleTasks.size} completed")
            sb.appendLine()
        }
 
        // Per employee section
        sb.appendLine("=== EMPLOYEE ACTIVITY ===")
        val byEmployee = tasks.filter { it.isCompleted && it.completedByName.isNotEmpty() }
            .groupBy { it.completedByName }
        byEmployee.forEach { (name, empTasks) ->
            sb.appendLine("Mechanic: $name (${empTasks.size} tasks completed)")
            empTasks.forEach { t ->
                val ciPlate = checkIns.find { it.id == t.checkInId }?.truckPlate ?: "?"
                sb.appendLine("  - ${t.taskName} on $ciPlate")
                if (t.notes.isNotEmpty()) sb.appendLine("    Note: ${t.notes}")
            }
            sb.appendLine()
        }
 
        binding.tvReport.text = sb.toString()
    }
 
    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
