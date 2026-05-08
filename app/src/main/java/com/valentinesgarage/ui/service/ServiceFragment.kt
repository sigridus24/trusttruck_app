package com.valentinesgarage.ui.service
 
import android.os.Bundle
import android.view.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.valentinesgarage.databinding.FragmentServiceBinding
import com.valentinesgarage.ui.adapter.TaskAdapter
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel
 
class ServiceFragment : Fragment() {
 
    private var _binding: FragmentServiceBinding? = null
    private val binding get() = _binding!!
    private val truckViewModel: TruckViewModel by activityViewModels()
    private val authViewModel: AuthViewModel by activityViewModels()
    private val args: ServiceFragmentArgs by navArgs()
    private lateinit var taskAdapter: TaskAdapter
 
    override fun onCreateView(inflater: LayoutInflater,
                              container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentServiceBinding.inflate(inflater, container, false)
        return binding.root
    }
 
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.tvTruckPlate.text = "Truck: ${args.truckPlate}"
 
        taskAdapter = TaskAdapter(
            currentUser = authViewModel.currentUser.value,
            onTaskToggled = { task -> truckViewModel.updateTask(task) },
            onNoteSaved = { task -> truckViewModel.updateTask(task) }
        )
        binding.rvTasks.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTasks.adapter = taskAdapter
 
        truckViewModel.getTasksForCheckIn(args.checkInId)
            .observe(viewLifecycleOwner) { tasks ->
                taskAdapter.submitList(tasks)
                val done = tasks.count { it.isCompleted }
                binding.tvProgress.text = "Progress: $done / ${tasks.size} tasks done"
            }
 
        authViewModel.currentUser.observe(viewLifecycleOwner) { user ->
            taskAdapter.currentUser = user
        }
    }
 
    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
