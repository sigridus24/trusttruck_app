package com.valentinesgarage.ui.dashboard
 
import android.os.Bundle
import android.view.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.valentinesgarage.R
import com.valentinesgarage.databinding.FragmentDashboardBinding
import com.valentinesgarage.ui.adapter.CheckInAdapter
import com.valentinesgarage.ui.viewmodel.TruckViewModel
 
class DashboardFragment : Fragment() {
 
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: TruckViewModel by activityViewModels()
    private lateinit var adapter: CheckInAdapter
 
    override fun onCreateView(inflater: LayoutInflater,
                              container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }
 
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setupRecyclerView()
        observeCheckIns()
 
        binding.fabCheckIn.setOnClickListener {
            findNavController().navigate(R.id.action_dashboard_to_checkIn)
        }
    }
 
    private fun setupRecyclerView() {
        adapter = CheckInAdapter { checkIn ->
            // Navigate to ServiceFragment with checkInId
            val action = DashboardFragmentDirections
                .actionDashboardToService(checkIn.id, checkIn.truckPlate)
            findNavController().navigate(action)
        }
        binding.rvCheckIns.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCheckIns.adapter = adapter
    }
 
    private fun observeCheckIns() {
        viewModel.checkIns.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            binding.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
    }
 
    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
